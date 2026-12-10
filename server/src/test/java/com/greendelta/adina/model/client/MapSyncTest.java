package com.greendelta.adina.model.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.greendelta.adina.model.Building;
import com.greendelta.adina.model.GeoMap;
import com.greendelta.adina.model.Street;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;

public class MapSyncTest {

	@Test
	public void createsNewBuildingsFromClientFeatures() {
		var map = new GeoMap().crs("EPSG:4326");

		var clientMap = new ClientMap(List.of(new GeoFeature(
			"Feature",
			Geometry.polygonOf(new Coordinate[]{
				new Coordinate(10.0, 50.0),
				new Coordinate(10.001, 50.0),
				new Coordinate(10.001, 50.001),
				new Coordinate(10.0, 50.0),
			}),
			Map.ofEntries(
				Map.entry("@type", "building"),
				Map.entry("id", -1),
				Map.entry("name", "Drawn building"),
				Map.entry("height", 12.5),
				Map.entry("groundArea", 85.0),
				Map.entry("heatDemand", 14000.0),
				Map.entry("peakLoad", 32.0),
				Map.entry("isHeated", true),
				Map.entry("isSupplyCenter", false),
				Map.entry("isIncluded", true),
				Map.entry("type", "MULTI_GENERATION"),
				Map.entry("constructionAge", "AGE_1979_1995")
			)
		)));

		MapSync.updateFromClient(map, clientMap);

		assertEquals(1, map.buildings().size());
		var created = map.buildings().getFirst();
		assertEquals("Drawn building", created.name());
		assertEquals(12.5, created.height(), 1e-6);
		assertEquals(85.0, created.groundArea(), 1e-6);
		assertEquals(14000.0, created.heatDemand(), 1e-6);
		assertEquals(32.0, created.peakLoad(), 1e-6);
		assertTrue(created.isHeated());
		assertTrue(created.isIncluded());
		assertFalse(created.isSupplyCenter());
		assertNotNull(created.coordinates());
		assertEquals(4, created.coordinates().length);
	}

	@Test
	public void removesBuildingsMissingFromClientMap() {
		var map = new GeoMap().crs("EPSG:4326");
		var retained = new Building()
			.name("Retained")
			.coordinates(square())
			.isHeated(true)
			.isIncluded(true);
		retained.id(1);
		var deleted = new Building()
			.name("Deleted")
			.coordinates(square())
			.isHeated(true)
			.isIncluded(true);
		deleted.id(2);
		map.buildings().add(retained);
		map.buildings().add(deleted);

		var clientMap = new ClientMap(List.of(new GeoFeature(
			"Feature",
			Geometry.polygonOf(square()),
			Map.of(
				"@type", "building",
				"id", 1,
				"name", "Retained"
			)
		)));

		MapSync.updateFromClient(map, clientMap);

		assertEquals(1, map.buildings().size());
		assertEquals(1, map.buildings().getFirst().id());
		assertEquals("Retained", map.buildings().getFirst().name());
	}


	@Test
	public void removesStreetsMissingFromClientMap() {
		var map = new GeoMap().crs("EPSG:4326");
		var retained = new Street().name("Retained");
		retained.id(1);
		var deleted = new Street().name("Deleted");
		deleted.id(2);
		map.streets().add(retained);
		map.streets().add(deleted);

		var clientMap = new ClientMap(List.of(new GeoFeature(
			"Feature",
			Geometry.lineOf(new Coordinate[]{
				new Coordinate(10.0, 50.0),
				new Coordinate(10.001, 50.0),
			}),
			Map.of(
				"@type", "street",
				"id", 1,
				"name", "Retained"
			)
		)));

		MapSync.updateFromClient(map, clientMap);

		assertEquals(1, map.streets().size());
		assertEquals(1, map.streets().getFirst().id());
		assertEquals("Retained", map.streets().getFirst().name());
	}
	private Coordinate[] square() {
		return new Coordinate[] {
			new Coordinate(10.0, 50.0),
			new Coordinate(10.001, 50.0),
			new Coordinate(10.001, 50.001),
			new Coordinate(10.0, 50.0),
		};
	}
}
