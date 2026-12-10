package com.greendelta.adina.examples;

import com.greendelta.adina.Tests;
import com.greendelta.adina.io.GeoImage;
import com.greendelta.adina.model.Project;
import java.awt.Color;
import java.io.File;
import javax.imageio.ImageIO;
import org.locationtech.jts.geom.Envelope;

public class GeoImageExample {

	public static void main(String[] args) {
		try (var db = Tests.db()) {
			var project = db.getAll(Project.class).getFirst();

			var envelope = new Envelope();
			for (var street : project.map().streets()) {
				for (var c : street.coordinates()) {
					envelope.expandToInclude(c);
				}
			}

			try (var img = GeoImage.of(1024, envelope)) {
				for (var street : project.map().streets()) {
					img.drawLine(street.coordinates(), Color.DARK_GRAY);
				}

				var buildingColor = new Color(216, 27, 96);
				for (var building : project.map().buildings()) {
					img.drawPolygon(building.coordinates(), buildingColor);
				}

				ImageIO.write(img.getImage(), "png", new File("target/project.png"));
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
