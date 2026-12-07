package com.greendelta.bioheating.io.citygml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.greendelta.bioheating.io.citygml.OsmStreet.OsmCoordinate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OsmStreetSplitTest {

	@Test
	void splitsWaysAtInnerJunctions() {
		// a side street that ends at the node 3 of the main street
		var main = way(1, 1, 2, 3, 4, 5);
		var side = way(2, 3, 10, 11);
		var pieces = OsmStreet.splitAtJunctions(List.of(main, side));

		assertEquals(3, pieces.size());
		assertPiece(main, pieces.get(0), 1, 2, 3);
		assertPiece(main, pieces.get(1), 3, 4, 5);
		// the junction is an end of the side street
		assertSame(side, pieces.get(2));
	}

	@Test
	void splitsCrossingWays() {
		var a = way(1, 1, 2, 3);
		var b = way(2, 10, 2, 11);
		var pieces = OsmStreet.splitAtJunctions(List.of(a, b));

		assertEquals(4, pieces.size());
		assertPiece(a, pieces.get(0), 1, 2);
		assertPiece(a, pieces.get(1), 2, 3);
		assertPiece(b, pieces.get(2), 10, 2);
		assertPiece(b, pieces.get(3), 2, 11);
	}

	@Test
	void splitsAtEachJunction() {
		var main = way(1, 1, 2, 3, 4, 5, 6);
		var pieces = OsmStreet.splitAtJunctions(
			List.of(main, way(2, 2, 20), way(3, 30, 4), way(4, 5, 50)));

		assertEquals(7, pieces.size());
		assertPiece(main, pieces.get(0), 1, 2);
		assertPiece(main, pieces.get(1), 2, 3, 4);
		assertPiece(main, pieces.get(2), 4, 5);
		assertPiece(main, pieces.get(3), 5, 6);
	}

	@Test
	void keepsWaysThatOnlyMeetAtTheirEnds() {
		var a = way(1, 1, 2, 3);
		var b = way(2, 3, 4, 5);
		var pieces = OsmStreet.splitAtJunctions(List.of(a, b));
		assertEquals(2, pieces.size());
		assertSame(a, pieces.get(0));
		assertSame(b, pieces.get(1));
	}

	@Test
	void keepsClosedWaysWithoutJunctions() {
		// the first node of a roundabout is also its last node
		var roundabout = way(1, 1, 2, 3, 4, 1);
		var pieces = OsmStreet.splitAtJunctions(List.of(roundabout));
		assertEquals(1, pieces.size());
		assertSame(roundabout, pieces.getFirst());
	}

	@Test
	void keepsWaysWithoutNodes() {
		var way = new OsmStreet(
			"way", 1, null, null, List.of(coordinateOf(1), coordinateOf(2)), null);
		var pieces = OsmStreet.splitAtJunctions(List.of(way, way(2, 1, 2, 3)));
		assertEquals(2, pieces.size());
		assertSame(way, pieces.getFirst());
	}

	private void assertPiece(OsmStreet way, OsmStreet piece, long... nodes) {
		assertEquals(way.id(), piece.id());
		assertEquals(way.tags(), piece.tags());
		var expectedNodes = new ArrayList<Long>();
		var expectedGeometry = new ArrayList<OsmCoordinate>();
		for (long node : nodes) {
			expectedNodes.add(node);
			expectedGeometry.add(coordinateOf(node));
		}
		assertEquals(expectedNodes, piece.nodes());
		assertEquals(expectedGeometry, piece.geometry());
	}

	/// Creates a way with the given nodes, where the coordinate of a node is
	/// derived from its ID.
	private OsmStreet way(long id, long... nodes) {
		var nodeList = new ArrayList<Long>();
		var geometry = new ArrayList<OsmCoordinate>();
		for (long node : nodes) {
			nodeList.add(node);
			geometry.add(coordinateOf(node));
		}
		return new OsmStreet(
			"way", id, null, nodeList, geometry, Map.of("name", "way " + id));
	}

	private OsmCoordinate coordinateOf(long node) {
		return new OsmCoordinate(48 + node / 1000.0, 11 + node / 1000.0);
	}
}
