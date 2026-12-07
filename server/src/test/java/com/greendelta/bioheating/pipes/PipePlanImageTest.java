package com.greendelta.bioheating.pipes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;

import com.greendelta.bioheating.model.Building;
import com.greendelta.bioheating.model.GeoMap;
import com.greendelta.bioheating.model.Project;
import com.greendelta.bioheating.model.Solution;
import com.greendelta.bioheating.model.SolutionEdge;
import com.greendelta.bioheating.model.SolutionNode;

class PipePlanImageTest {

	private static final int WHITE = Color.WHITE.getRGB();

	@Test
	void envelopeContainsBuildingsAndPipesWithBuffer() {
		var env = PipePlanImage.envelopeOf(solution());

		// the buildings cover x = 0..110 and y = 0..10, the pipes run down
		// to y = -50; the buffer is 3% of the longer side: 0.03 * 110 = 3.3
		assertEquals(-3.3, env.getMinX(), 1e-9);
		assertEquals(113.3, env.getMaxX(), 1e-9);
		assertEquals(-53.3, env.getMinY(), 1e-9);
		assertEquals(13.3, env.getMaxY(), 1e-9);
	}

	@Test
	void envelopeOfEmptySolutionIsEmpty() {
		var solution = new Solution().project(new Project().map(new GeoMap()));
		assertTrue(PipePlanImage.envelopeOf(solution).isNull());
	}

	@Test
	void imageShowsPipesOutsideOfTheBuildings() throws Exception {
		var solution = solution();
		var res = PipePlanImage.create(solution);
		assertFalse(res.isError(), () -> res.error());
		var image = ImageIO.read(new ByteArrayInputStream(res.value()));
		assertEquals(1024, image.getWidth());

		// the pipe along y = -50 is below the buildings
		var env = PipePlanImage.envelopeOf(solution);
		int x = (int) Math.round(
			(55 - env.getMinX()) * (image.getWidth() - 1) / env.getWidth());
		int y = (int) Math.round(
			(env.getMaxY() + 50) * (image.getHeight() - 1) / env.getHeight());
		assertNotEquals(WHITE, image.getRGB(x, y));

		assertBorderIsEmpty(image, 10);
	}

	/// Checks that nothing is drawn within the given distance to the border
	/// of the image.
	private void assertBorderIsEmpty(BufferedImage image, int distance) {
		int w = image.getWidth();
		int h = image.getHeight();
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				boolean isBorder = x < distance
					|| y < distance
					|| x >= w - distance
					|| y >= h - distance;
				if (isBorder) {
					assertEquals(WHITE, image.getRGB(x, y), "pixel " + x + "," + y);
				}
			}
		}
	}

	/// A solution with a supply center and a heated building that are
	/// connected by pipes which run 50 m south of the buildings:
	///
	/// ```
	///  [supply]          [heated]     y = 0..10
	///     |                  |
	///     +------------------+        y = -50
	/// ```
	private Solution solution() {
		var supply = new Building()
			.isSupplyCenter(true)
			.coordinates(square(0, 0));
		var heated = new Building()
			.isHeated(true)
			.isIncluded(true)
			.heatDemand(20_000)
			.peakLoad(10)
			.coordinates(square(100, 0));

		var map = new GeoMap();
		map.buildings().add(supply);
		map.buildings().add(heated);
		var solution = new Solution().project(new Project().map(map));

		var n1 = new SolutionNode().building(supply).x(5).y(5);
		var n2 = new SolutionNode().x(5).y(-50);
		var n3 = new SolutionNode().x(105).y(-50);
		var n4 = new SolutionNode().building(heated).x(105).y(5);
		solution.nodes().addAll(java.util.List.of(n1, n2, n3, n4));
		solution.edges().add(edge(n1, n2));
		solution.edges().add(edge(n2, n3));
		solution.edges().add(edge(n3, n4));
		return solution;
	}

	private SolutionEdge edge(SolutionNode source, SolutionNode target) {
		var coordinates = new Coordinate[] {
			new Coordinate(source.x(), source.y()),
			new Coordinate(target.x(), target.y()),
		};
		return new SolutionEdge()
			.source(source)
			.target(target)
			.length(coordinates[0].distance(coordinates[1]))
			.coordinates(coordinates);
	}

	private Coordinate[] square(double x, double y) {
		return new Coordinate[] {
			new Coordinate(x, y),
			new Coordinate(x + 10, y),
			new Coordinate(x + 10, y + 10),
			new Coordinate(x, y + 10),
			new Coordinate(x, y),
		};
	}
}
