package com.greendelta.bioheating.io.citygml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class OsmClientTest {

	private static final String WAY = """
		{
		  "type": "way",
		  "id": 24242892,
		  "bounds": {
		    "minlat": 52.5181905, "minlon": 13.3804278,
		    "maxlat": 52.5183966, "maxlon": 13.3834866
		  },
		  "nodes": [10889616106, 10889595201],
		  "geometry": [
		    { "lat": 52.5183966, "lon": 13.3834866 },
		    { "lat": 52.5181905, "lon": 13.3804278 }
		  ],
		  "tags": { "highway": "residential", "name": "Test street" }
		}""";

	@Test
	void readsTheStreetsOfAnAnswer() {
		var res = OsmClient.parse(200, """
			{
			  "version": 0.6,
			  "generator": "Overpass API",
			  "elements": [%s]
			}""".formatted(WAY));
		assertTrue(res.isOk());
		assertEquals(1, res.value().size());
		var street = res.value().getFirst();
		assertEquals(24242892L, street.id());
		assertEquals("Test street", street.tags().get("name"));
		assertEquals(2, street.geometry().size());
	}

	@Test
	void acceptsAnAnswerWithoutStreets() {
		var res = OsmClient.parse(200, "{\"elements\": []}");
		assertTrue(res.isOk());
		assertTrue(res.value().isEmpty());
	}

	@Test
	void rejectsOtherStatusCodes() {
		for (int status : List.of(400, 429, 500, 502, 503, 504)) {
			var res = OsmClient.parse(status, "{\"elements\": []}");
			assertTrue(res.isError(), "status " + status);
		}
	}

	/// These are answers that the public servers sent with the status `200 OK`.
	@Test
	void rejectsErrorsThatAreSentAsSuccess() {
		// a blocked client
		var blocked = OsmClient.parse(200,
			"{\"error\": \"You are permanently banned from overpass-api.de.\"}");
		assertTrue(blocked.isError());
		assertTrue(blocked.error().contains("permanently banned"));

		// a server without database, or a rejected query
		var html = OsmClient.parse(200, """
			<?xml version="1.0" encoding="UTF-8"?>
			<html><body>
			<p><strong style="color:#FF0000">Error</strong>: runtime error:
			open64: 0 Success /osm3s_osm_base duplicate_query </p>
			</body></html>""");
		assertTrue(html.isError());
		assertTrue(html.error().contains("duplicate_query"));

		// a query that was aborted by the server
		var aborted = OsmClient.parse(200, """
			{
			  "elements": [%s],
			  "remark": "runtime error: Query timed out in \\"query\\" at line 1 after 61 seconds."
			}""".formatted(WAY));
		assertTrue(aborted.isError());
		assertTrue(aborted.error().contains("Query timed out"));
	}

	@Test
	void rejectsAnswersWithoutElements() {
		assertTrue(OsmClient.parse(200, "").isError());
		assertTrue(OsmClient.parse(200, "[]").isError());
		assertTrue(OsmClient.parse(200, "{}").isError());
		assertTrue(OsmClient.parse(200, "{\"elements\": {}}").isError());
	}

	@Test
	void changesTheServerInEachTrial() {
		var servers = List.of("a", "b", "c");
		assertEquals("a", OsmClient.serverOf(1, servers));
		assertEquals("b", OsmClient.serverOf(2, servers));
		assertEquals("c", OsmClient.serverOf(3, servers));
		assertEquals("a", OsmClient.serverOf(4, servers));
		assertEquals("a", OsmClient.serverOf(2, List.of("a")));
	}
}
