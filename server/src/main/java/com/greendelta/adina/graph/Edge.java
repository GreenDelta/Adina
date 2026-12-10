package com.greendelta.adina.graph;

import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.geom.LineString;

public record Edge(
	long id,
	Node source,
	Node target,
	LineString line,
	double length
) {
	Envelope envelope() {
		return line.getEnvelopeInternal();
	}
}
