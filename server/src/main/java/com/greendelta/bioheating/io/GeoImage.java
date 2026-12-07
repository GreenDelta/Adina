package com.greendelta.bioheating.io;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Polygon;

/// An image of a rectangular region of a map. The envelope of the region is
/// mapped to the full image, without a margin: a coordinate on the border of
/// the envelope is drawn on the border of the image. Thus, the envelope should
/// be a bit larger than the things that are drawn.
public class GeoImage implements AutoCloseable {

	private final double scaleX;
	private final double scaleY;
	private final double minX;
	private final double maxY;
	private final BufferedImage image;
	private final Graphics2D g;

	private GeoImage(int width, int height, Envelope envelope) {
		this.scaleX = scaleOf(width, envelope.getWidth());
		this.minX = envelope.getMinX();
		this.scaleY = scaleOf(height, envelope.getHeight());
		this.maxY = envelope.getMaxY();
		image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		g = image.createGraphics();
		g.setRenderingHint(
			RenderingHints.KEY_ANTIALIASING,
			RenderingHints.VALUE_ANTIALIAS_ON
		);
		g.setBackground(Color.WHITE);
		g.clearRect(0, 0, width, height);
	}

	public static GeoImage of(int maxSize, Envelope envelope) {
		var dims = dimensionsOf(maxSize, envelope);
		var env = envelope != null ? envelope : new Envelope();
		return new GeoImage(dims[0], dims[1], env);
	}

	/// The pixels per map unit, so that the extent of the envelope is mapped
	/// to the pixels from `0` to `size - 1`.
	private static double scaleOf(int size, double extent) {
		return extent > 0 ? (size - 1) / extent : 0;
	}

	private static int[] dimensionsOf(int maxSize, Envelope envelope) {
		if (envelope == null)
			return new int[] { maxSize, maxSize };

		double width = envelope.getWidth();
		double height = envelope.getHeight();
		if (width <= 0 || height <= 0)
			return new int[] { maxSize, maxSize };

		if (width >= height) {
			int dimY = (int) Math.round(maxSize * (height / width));
			return new int[] {maxSize, Math.max(1, dimY)};
		}
		int dimX = (int) Math.round(maxSize * (width / height));
		return new int[] {Math.max(1, dimX), maxSize};
	}

	public BufferedImage getImage() {
		return image;
	}

	public void draw(Polygon polygon, Color color) {
		if (polygon != null) {
			drawPolygon(polygon.getCoordinates(), color);
		}
	}

	public void draw(Polygon polygon, Color border, Color fill) {
		if (polygon != null) {
			drawPolygon(polygon.getCoordinates(), border, fill);
		}
	}

	public void draw(LineString line, Color color) {
		if (line != null) {
			drawLine(line.getCoordinates(), color);
		}
	}

	public void draw(LineString line, Color color, float strokeWidth) {
		if (line != null) {
			drawLine(line.getCoordinates(), color, strokeWidth);
		}
	}

	public void drawPolygon(Coordinate[] cs, Color color) {
		if (cs == null || color == null) return;
		var fill = new Color(
			color.getRed(),
			color.getGreen(),
			color.getBlue(),
			128
		);
		drawPolygon(cs, color, fill);
	}

	public void drawPolygon(Coordinate[] cs, Color border, Color fill) {
		var shape = shapeOf(cs);
		shape.fillPolygon(g, fill);
		shape.drawPolygon(g, border);
	}

	public void drawLine(Coordinate[] cs, Color color) {
		if (cs == null || color == null) return;
		var shape = shapeOf(cs);
		shape.drawLine(g, color);
	}

	public void drawLine(Coordinate[] cs, Color color, float strokeWidth) {
		if (cs == null || color == null) return;
		var shape = shapeOf(cs);
		shape.drawLine(g, color, strokeWidth);
	}

	@Override
	public void close() {
		g.dispose();
	}

	private Shape shapeOf(Coordinate[] cs) {
		int n = cs.length;
		var xs = new int[n];
		var ys = new int[n];
		for (int i = 0; i < n; i++) {
			var point = cs[i];
			xs[i] = (int) Math.round((point.getX() - minX) * scaleX);
			// the y-axis of the image points down
			ys[i] = (int) Math.round((maxY - point.getY()) * scaleY);
		}
		return new Shape(xs, ys, n);
	}

	private record Shape(int[] xs, int[] ys, int n) {
		void fillPolygon(Graphics2D g2d, Color color) {
			g2d.setColor(color);
			g2d.fillPolygon(xs, ys, n);
		}

		void drawPolygon(Graphics2D g2d, Color color) {
			g2d.setColor(color);
			g2d.drawPolygon(xs, ys, n);
		}

		void drawLine(Graphics2D g2d, Color color) {
			g2d.setColor(color);
			for (int j = 1; j < n; j++) {
				int i = j - 1;
				g2d.drawLine(xs[i], ys[i], xs[j], ys[j]);
			}
		}

		void drawLine(Graphics2D g2d, Color color, float strokeWidth) {
			var oldStroke = g2d.getStroke();
			g2d.setStroke(
				new BasicStroke(
					strokeWidth,
					BasicStroke.CAP_ROUND,
					BasicStroke.JOIN_ROUND
				)
			);
			g2d.setColor(color);
			for (int j = 1; j < n; j++) {
				int i = j - 1;
				g2d.drawLine(xs[i], ys[i], xs[j], ys[j]);
			}
			g2d.setStroke(oldStroke);
		}
	}
}
