package com.greendelta.bioheating.io.citygml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.greendelta.bioheating.citygml.GmlAddress;
import com.greendelta.bioheating.citygml.GmlBuilding;
import com.greendelta.bioheating.model.Building;
import com.greendelta.bioheating.model.BuildingType;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;

class BuildingProcessorTest {

	private static final GmlAddress ADDRESS = new GmlAddress(
		"Germany", "Berlin", "10115", "Main Street", "1");

	/// Heated buildings get a type of the prediction model that is estimated
	/// from the geometry; all buildings that are not heated get the type OTHER.
	@Test
	void assignsOtherToBuildingsThatAreNotHeated() {
		var buildings = map(
			// a residential building with an address
			gml("heated", 0, 100, 8, "31001_1010", ADDRESS),
			// a function that is not heated: "Gartenhaus"
			gml("function", 100, 100, 8, "31001_1313", ADDRESS),
			// too small
			gml("small", 200, 10, 8, "31001_1010", ADDRESS),
			// too low
			gml("low", 300, 100, 1.5, "31001_1010", ADDRESS),
			// neither an address nor a known function
			gml("unknown", 400, 100, 8, null, null)
		);

		assertEquals(5, buildings.size());
		for (var b : buildings) {
			if (b.cityId().equals("heated")) {
				assertTrue(b.isHeated());
				assertNotEquals(BuildingType.OTHER, b.type());
				assertEquals(BuildingType.SINGLE_FAMILY, b.type());
			} else {
				assertFalse(b.isHeated(), b.cityId());
				assertEquals(BuildingType.OTHER, b.type(), b.cityId());
			}
			assertTrue(b.warmWaterFraction() > 0, b.cityId());
		}
	}

	private static List<Building> map(GmlBuilding... gmls) {
		var res = BuildingProcessor.map(BuildingShape.allOf(List.of(gmls)));
		assertTrue(res.isOk());
		return res.value();
	}

	/// A building with a square ground surface of the given area at the given
	/// x-position.
	private static GmlBuilding gml(
		String id,
		double x,
		double area,
		double height,
		String function,
		GmlAddress address
	) {
		double d = Math.sqrt(area);
		var polygon = new GeometryFactory().createPolygon(new Coordinate[] {
			new Coordinate(x, 0),
			new Coordinate(x + d, 0),
			new Coordinate(x + d, d),
			new Coordinate(x, d),
			new Coordinate(x, 0),
		});
		return new GmlBuilding(
			id, address, polygon, height, function, null, Map.of());
	}
}
