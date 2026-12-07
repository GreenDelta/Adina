package com.greendelta.bioheating.io.citygml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.greendelta.bioheating.model.Building;
import com.greendelta.bioheating.model.GeoMap;
import com.greendelta.bioheating.model.Street;
import com.greendelta.bioheating.services.CodedException;
import com.greendelta.bioheating.services.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;

class OsmStreetFetchTest {

	@Test
	void addsOnlyStreetsWithNewOsmIds() {
		var map = new GeoMap();
		var existing = new Street().osmId(1).name("existing").isExcluded(true);
		map.streets().add(existing);

		int added = OsmStreetFetch.addNew(map, List.of(
			new Street().osmId(1).name("fetched again"),
			new Street().osmId(2).name("new")
		));

		assertEquals(1, added);
		assertEquals(2, map.streets().size());
		assertEquals("existing", map.streets().get(0).name());
		assertTrue(map.streets().get(0).isExcluded());
		assertEquals("new", map.streets().get(1).name());
	}

	@Test
	void addsAllPartsOfNewStreets() {
		var map = new GeoMap();
		map.streets().add(new Street().osmId(1).name("existing"));

		// the parts of a street have the same OSM ID
		int added = OsmStreetFetch.addNew(map, List.of(
			new Street().osmId(1).name("known, part 1"),
			new Street().osmId(1).name("known, part 2"),
			new Street().osmId(2).name("new, part 1"),
			new Street().osmId(2).name("new, part 2"),
			new Street().osmId(2).name("new, part 3")
		));

		assertEquals(3, added);
		var names = map.streets().stream().map(Street::name).toList();
		assertEquals(
			List.of("existing", "new, part 1", "new, part 2", "new, part 3"),
			names);
	}

	/// The check is done before the streets are fetched; there is no request
	/// to the OSM server in this test.
	@Test
	void rejectsTooLargeAreas() {
		var map = new GeoMap().crs("EPSG:25832");
		map.buildings().add(buildingAt(690_000, 5_330_000));
		map.buildings().add(buildingAt(690_000 + 10_001, 5_330_000));

		var e = assertThrows(
			CodedException.class, () -> OsmStreetFetch.into(map));
		assertEquals(ErrorCode.PROJECT_AREA_TOO_LARGE, e.code());
	}

	@Test
	void checksWidthAndHeightOfTheArea() {
		var map = new GeoMap();
		map.buildings().add(buildingAt(0, 0));
		assertFalse(OsmBounds.isTooLarge(OsmBounds.envelopeOf(map)));

		// 10 km x 10 km is allowed
		map.buildings().add(buildingAt(9_990, 9_990));
		assertFalse(OsmBounds.isTooLarge(OsmBounds.envelopeOf(map)));

		map.buildings().add(buildingAt(0, 10_001));
		assertTrue(OsmBounds.isTooLarge(OsmBounds.envelopeOf(map)));
	}

	@Test
	void repeatsQueriesOnlyWhenTheServerIsBusy() {
		assertTrue(OsmClient.isBusy(429));
		assertTrue(OsmClient.isBusy(504));
		assertFalse(OsmClient.isBusy(400));
		assertFalse(OsmClient.isBusy(500));
	}

	/// A building of 10 m x 10 m with the given lower left corner.
	private static Building buildingAt(double x, double y) {
		return new Building().coordinates(new Coordinate[] {
			new Coordinate(x, y),
			new Coordinate(x + 10, y),
			new Coordinate(x + 10, y + 10),
			new Coordinate(x, y + 10),
			new Coordinate(x, y),
		});
	}
}
