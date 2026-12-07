package com.greendelta.bioheating.io.citygml;

import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.openlca.commons.Res;
import org.openlca.commons.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OsmClient implements AutoCloseable {

	/// The maximum time to wait for the response of a query.
	private static final Duration TIMEOUT = Duration.ofMinutes(3);

	/// The maximum number of trials for a query when the server is busy.
	private static final int MAX_TRIALS = 10;

	private final Logger log = LoggerFactory.getLogger(getClass());
	private final String api;
	private final HttpClient http;

	private OsmClient(String api) {
		this.api = Objects.requireNonNull(api);
		this.http = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(20))
			.build();
	}

	public static OsmClient of(String api) {
		return Strings.isBlank(api) ? getDefault() : new OsmClient(api);
	}

	public static OsmClient getDefault() {
		return new OsmClient("https://overpass-api.de/api/interpreter");
	}

	/// Queries the streets within the given bounds. When the server is busy,
	/// the query is repeated after a short time, up to `MAX_TRIALS` times. All
	/// other errors and timeouts are directly returned.
	public Res<List<OsmStreet>> queryStreets(OsmBounds bounds) {
		try {
			var query = String.format(Locale.US,
				"[out:json];way[highway](%f,%f,%f,%f);out geom;",
				bounds.south(),
				bounds.west(),
				bounds.north(),
				bounds.east()
			);
			var formData = "data=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
			var request = HttpRequest.newBuilder()
				.uri(URI.create(api))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.timeout(TIMEOUT)
				.POST(HttpRequest.BodyPublishers.ofString(formData))
				.build();

			for (int trial = 1; ; trial++) {
				var response = http.send(
					request, HttpResponse.BodyHandlers.ofString());
				int status = response.statusCode();
				if (status == 200) {
					var mapper = new ObjectMapper();
					var elements = mapper.readTree(response.body()).get("elements");
					return OsmStreet.allFrom(elements, mapper);
				}
				if (!isBusy(status) || trial >= MAX_TRIALS) {
					return Res.error("HTTP error: " + status + " - " + response.body());
				}
				log.warn(
					"OSM server is busy (HTTP {}) in trial {}; waiting for next trial",
					status, trial);
				Thread.sleep(1000);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return Res.error("fetching OSM streets was interrupted", e);
		} catch (Exception e) {
			return Res.error("fetching OSM streets failed", e);
		}
	}

	/// The Overpass API answers with `429 Too Many Requests` when there are too
	/// many requests from a client and with `504 Gateway Timeout` when the
	/// server load is too high.
	static boolean isBusy(int status) {
		return status == 429 || status == 504;
	}

	@Override
	public void close() {
		http.close();
	}
}
