package com.greendelta.bioheating.io.citygml;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import org.openlca.commons.Res;
import org.openlca.commons.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OsmClient implements AutoCloseable {

	/// The public servers of the Overpass API in the order in which they are
	/// queried, see wiki.openstreetmap.org/wiki/Overpass_API.
	private static final List<String> SERVERS = List.of(
		"https://ovp.dresel.systems/api/interpreter",
		"https://overpass-api.de/api/interpreter",
		"https://overpass.private.coffee/api/interpreter"
	);

	/// The maximum time to wait for the response of a query. It is also set
	/// as the timeout of the query, so that a server does not continue to work
	/// on a query for which we do not wait anymore.
	private static final Duration TIMEOUT = Duration.ofMinutes(1);

	/// The maximum number of trials for a query. The public servers are often
	/// busy or not available, so each trial goes to the next server of the
	/// list. After each round through all servers, we wait a bit longer (1, 2,
	/// 3, ... seconds) because the servers limit clients that send too many
	/// queries in a short time.
	private static final int MAX_TRIALS = 10;

	private final Logger log = LoggerFactory.getLogger(getClass());
	private final List<String> servers;
	private final HttpClient http;

	private OsmClient(List<String> servers) {
		this.servers = servers;
		this.http = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(20))
			.build();
	}

	/// Creates a client that only queries the server with the given URL.
	public static OsmClient of(String api) {
		return Strings.isBlank(api) ? getDefault() : new OsmClient(List.of(api));
	}

	public static OsmClient getDefault() {
		return new OsmClient(SERVERS);
	}

	/// Queries the streets within the given bounds. When a server does not
	/// answer with the requested streets, the query is sent to the next server,
	/// up to `MAX_TRIALS` times.
	public Res<List<OsmStreet>> queryStreets(OsmBounds bounds) {
		var query = String.format(Locale.US,
			"[out:json][timeout:%d];way[highway](%f,%f,%f,%f);out geom;",
			TIMEOUT.toSeconds(),
			bounds.south(),
			bounds.west(),
			bounds.north(),
			bounds.east()
		);
		var formData = "data=" + URLEncoder.encode(query, StandardCharsets.UTF_8);

		for (int trial = 1; ; trial++) {
			var server = serverOf(trial, servers);
			// a server can keep a query in its queue for a while, so we log
			// when we start to wait and when we get the answer
			log.info("Send OSM query to {}, trial {}", server, trial);
			long start = System.currentTimeMillis();
			try {
				var res = query(server, formData);
				long time = System.currentTimeMillis() - start;
				if (res.isOk()) {
					log.info("OSM server {} answered after {} ms", server, time);
					return res;
				}
				log.warn(
					"OSM query failed at {} after {} ms in trial {}: {}",
					server, time, trial, res.error());
				if (trial >= MAX_TRIALS) {
					return Res.error(
						"no OSM server answered the query; the last error was from "
							+ server + ": " + res.error());
				}
				if (trial % servers.size() == 0) {
					int round = trial / servers.size();
					Thread.sleep(round * 1000L);
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return Res.error("fetching OSM streets was interrupted", e);
			}
		}
	}

	/// The server of the given trial (starting with 1): each trial goes to the
	/// next server of the list, starting again with the first server after the
	/// last one. This is package-private for testing.
	static String serverOf(int trial, List<String> servers) {
		return servers.get((trial - 1) % servers.size());
	}

	private Res<List<OsmStreet>> query(String server, String formData)
		throws InterruptedException {
		try {
			var request = HttpRequest.newBuilder()
				.uri(URI.create(server))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.timeout(TIMEOUT)
				.POST(HttpRequest.BodyPublishers.ofString(formData))
				.build();
			var response = http.send(request, HttpResponse.BodyHandlers.ofString());
			return parse(response.statusCode(), response.body());
		} catch (InterruptedException e) {
			throw e;
		} catch (ConnectException e) {
			return Res.error("could not connect to the server");
		} catch (HttpTimeoutException e) {
			return Res.error(
				"no answer within " + TIMEOUT.toSeconds() + " seconds");
		} catch (Exception e) {
			return Res.error("the query failed: " + e.getMessage());
		}
	}

	/// Reads the streets from the response of a server. The status code alone
	/// does not tell whether a query was successful: the servers also answer
	/// with `200 OK` when a client is blocked (a JSON object with an `error`),
	/// when the database is not available or a query is rejected (an HTML
	/// page), or when the query was aborted, e.g. in a timeout (a JSON object
	/// with a `remark` about the error and incomplete `elements`). This is
	/// package-private for testing.
	static Res<List<OsmStreet>> parse(int status, String body) {
		if (status != 200)
			return Res.error("HTTP " + status + ": " + abbreviate(body));

		var mapper = new ObjectMapper();
		JsonNode root;
		try {
			root = mapper.readTree(body);
		} catch (Exception e) {
			return Res.error("the answer is not JSON: " + abbreviate(body));
		}
		if (root == null || !root.isObject())
			return Res.error("the answer is not a JSON object: " + abbreviate(body));

		var error = root.get("error");
		if (error != null)
			return Res.error("the server answered with an error: " + textOf(error));
		var remark = root.get("remark");
		if (remark != null && textOf(remark).toLowerCase(Locale.ROOT).contains("error"))
			return Res.error("the query was aborted: " + textOf(remark));

		var elements = root.get("elements");
		if (elements == null || !elements.isArray())
			return Res.error("the answer contains no elements: " + abbreviate(body));
		return OsmStreet.allFrom(elements, mapper);
	}

	private static String textOf(JsonNode node) {
		return node.isString() ? node.asString() : node.toString();
	}

	/// The first characters of the given answer of a server for error messages,
	/// without the tags and line breaks of HTML pages.
	private static String abbreviate(String body) {
		if (body == null)
			return "";
		var text = body.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").strip();
		return text.length() <= 300 ? text : text.substring(0, 300) + "...";
	}

	@Override
	public void close() {
		http.close();
	}
}
