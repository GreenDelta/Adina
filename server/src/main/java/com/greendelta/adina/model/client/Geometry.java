package com.greendelta.adina.model.client;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.greendelta.adina.model.client.Geometry.GeoLine;
import com.greendelta.adina.model.client.Geometry.GeoPolygon;
import java.util.ArrayList;
import java.util.List;
import org.locationtech.jts.geom.Coordinate;

@JsonTypeInfo(
	use = JsonTypeInfo.Id.NAME,
	include = JsonTypeInfo.As.PROPERTY,
	property = "type"
)
@JsonSubTypes(
	{
		@JsonSubTypes.Type(value = GeoPolygon.class, name = "Polygon"),
		@JsonSubTypes.Type(value = GeoLine.class, name = "LineString"),
	}
)
public sealed interface Geometry {
	static GeoPolygon polygonOf(Coordinate[] cs) {
		var ring = new ArrayList<List<Double>>(cs.length);
		for (var c : cs) {
			ring.add(List.of(c.x, c.y));
		}
		return new GeoPolygon(List.of(ring));
	}

	static GeoLine lineOf(Coordinate[] cs) {
		var line = new ArrayList<List<Double>>(cs.length);
		for (var c : cs) {
			line.add(List.of(c.x, c.y));
		}
		return new GeoLine(line);
	}

	record GeoPolygon(List<List<List<Double>>> coordinates) implements Geometry {}

	record GeoLine(List<List<Double>> coordinates) implements Geometry {}
}
