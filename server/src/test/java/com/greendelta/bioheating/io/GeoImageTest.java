package com.greendelta.bioheating.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Color;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;

class GeoImageTest {

	@Test
	void usesMaxWidthForWideEnvelopes() {
		try (var image = GeoImage.of(1024, new Envelope(0, 200, 0, 100))) {
			var img = image.getImage();
			assertEquals(1024, img.getWidth());
			assertEquals(512, img.getHeight());
		}
	}

	@Test
	void usesMaxHeightForTallEnvelopes() {
		try (var image = GeoImage.of(1024, new Envelope(0, 100, 0, 200))) {
			var img = image.getImage();
			assertEquals(512, img.getWidth());
			assertEquals(1024, img.getHeight());
		}
	}

	@Test
	void mapsTheEnvelopeToTheFullImage() {
		var envelope = new Envelope(100, 300, 50, 150);
		try (var image = GeoImage.of(1024, envelope)) {
			// the border of the envelope
			image.drawLine(new Coordinate[] {
				new Coordinate(100, 50),
				new Coordinate(300, 50),
				new Coordinate(300, 150),
				new Coordinate(100, 150),
				new Coordinate(100, 50),
			}, Color.BLACK);

			var img = image.getImage();
			int right = img.getWidth() - 1;
			int bottom = img.getHeight() - 1;
			int black = Color.BLACK.getRGB();
			assertEquals(black, img.getRGB(0, 0));
			assertEquals(black, img.getRGB(right, 0));
			assertEquals(black, img.getRGB(right, bottom));
			assertEquals(black, img.getRGB(0, bottom));
			assertEquals(black, img.getRGB(right / 2, 0));
			assertEquals(black, img.getRGB(right / 2, bottom));
			assertEquals(black, img.getRGB(0, bottom / 2));
			assertEquals(black, img.getRGB(right, bottom / 2));
			// the inner part is empty
			assertEquals(
				Color.WHITE.getRGB(), img.getRGB(right / 2, bottom / 2));
		}
	}
}
