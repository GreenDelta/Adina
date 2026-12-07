package com.greendelta.bioheating.io.citygml;

import com.greendelta.bioheating.io.CoordinateTransformer;
import com.greendelta.bioheating.model.GeoMap;
import org.locationtech.jts.geom.Envelope;
import org.openlca.commons.Res;

/// The south-west and north-east coordinates (in WGS 84) of a rectangle for
/// which we want to query the streets from Open-Street-Map (OSM).
public record OsmBounds(double south, double west, double north, double east) {

	/// The maximum width and height in meters of the area of the buildings for
	/// which streets are fetched. It protects the OSM server (and our server)
	/// from queries for huge areas, e.g. when buildings from different parts of
	/// the country are uploaded into one project. The value is also contained
	/// in the message of the error code `PROJECT_AREA_TOO_LARGE` in the UI.
	static final double MAX_EXTENT = 10_000;

	/// Calculates the query bounds for the buildings in the given map. It is
	/// the most south-east point -50m and north-east point +50m of the buildings
	/// translated from UTM to WGS 84.
	static Res<OsmBounds> of(GeoMap map) {
		if (map == null || map.buildings().isEmpty())
			return Res.error("no buildings to calculate bound from");

		var env = envelopeOf(map);
		if (env.isNull())
			return Res.error("no coordinates found for buildings in map");
		if (isTooLarge(env)) {
			return Res.error("the area of the buildings is larger than "
				+ MAX_EXTENT + " m");
		}

		var transRes = CoordinateTransformer.toWgs84From(map);
		if (transRes.isError()) return transRes.wrapError(
			"could not create CRS converter"
		);
		var trans = transRes.value();

		// add a 50 m buffer on each side
		var minRes = trans.project(env.getMinX() - 50, env.getMinY() - 50);
		if (minRes.isError())
			return minRes.wrapError("bounds transform failed");
		var southWest = minRes.value();

		var maxRes = trans.project(env.getMaxX() + 50, env.getMaxY() + 50);
		if (maxRes.isError())
			return maxRes.wrapError("bounds transform failed");
		var northEast = maxRes.value();

		return Res.ok(
			new OsmBounds(southWest.y, southWest.x, northEast.y, northEast.x)
		);
	}

	/// The envelope of the buildings of the given map in the coordinates of
	/// the map; it is empty (`isNull`) when there are no building coordinates.
	static Envelope envelopeOf(GeoMap map) {
		var env = new Envelope();
		for (var building : map.buildings()) {
			var cs = building.coordinates();
			if (cs == null) continue;
			for (var c : cs) {
				env.expandToInclude(c);
			}
		}
		return env;
	}

	static boolean isTooLarge(Envelope env) {
		return env.getWidth() > MAX_EXTENT || env.getHeight() > MAX_EXTENT;
	}

	@Override
	public String toString() {
		return (
			"Bounds [SW=(" +
			south +
			", " +
			west +
			"), NE=(" +
			north +
			", " +
			east +
			")]"
		);
	}
}
