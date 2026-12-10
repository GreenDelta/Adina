package com.greendelta.adina.io;

import java.util.OptionalInt;

import org.locationtech.proj4j.CRSFactory;
import org.openlca.commons.Res;
import org.openlca.commons.Strings;

public record CrsId(int code, String value) {

	/// [EPSG:4326](https://epsg.io/4326), this is the standard CRS in GeoJSON.
	/// Also, OpenStreetMap data are provided in this CRS.
	public static CrsId wgs84() {
		return new CrsId(4326, "EPSG:4326");
	}

	/// [EPSG:25832](https://epsg.io/25832), ETRS89 / UTM zone 32N, often used
	/// for CityGML data in Germany.
	public static CrsId utm32() {
		return new CrsId(25832, "EPSG:25832");
	}

	/// [EPSG:25833](https://epsg.io/25833), ETRS89 / UTM zone 33N, often used
	/// for CityGML data in Germany.
	public static CrsId utm33() {
		return new CrsId(25833, "EPSG:25833");
	}

	public static Res<CrsId> utmFromWGS84(double longitude, double latitude) {
		if (longitude < -180
			|| longitude > 180
			|| latitude < -90
			|| latitude > 90) {
			return Res.error("Invalid WGS84 coordinates provided");
		}
		int zone = (int) Math.floor((longitude + 180) / 6) + 1;
		int code = 25800 + zone;
		var id = of(code);
		try {
			var crs = new CRSFactory().createFromName(id.value);
			return crs != null
				? Res.ok(id)
				: Res.error("Unknown CRS: " + id.value);
		} catch (Exception e) {
			return Res.error("Failed to lookup CRS: " + id.value, e);
		}
	}

	public static CrsId of(int code) {
		return new CrsId(code, "EPSG:" + code);
	}

	@Override
	public int hashCode() {
		return code;
	}

	@Override
	public String toString() {
		return value;
	}

	public boolean isValid() {
		return code > 0 && !Strings.isBlank(value);
	}

	public static CrsId parse(String id) {
		if (id == null || id.isBlank()) return new CrsId(-1, "");

		var part = new StringBuilder();
		boolean isNextCode = false;
		for (int i = 0; i < id.length(); i++) {
			var c = id.charAt(i);
			if (isPart(c)) {
				part.append(c);
				continue;
			}

			if (isNextCode) {
				var code = eatInt(part);
				if (code.isPresent()) return CrsId.of(code.getAsInt());
				continue;
			}

			var next = part.toString();
			part.setLength(0);
			switch (next.toUpperCase()) {
				case "EPSG" -> isNextCode = true;
				case "ETRS89_UTM32" -> {
					return utm32();
				}
				case "ETRS89_UTM33" -> {
					return utm33();
				}
			}
		}

		if (!part.isEmpty()) {
			if (isNextCode) {
				var code = eatInt(part);
				if (code.isPresent()) return CrsId.of(code.getAsInt());
			} else {
				switch (part.toString().toUpperCase()) {
					case "ETRS89_UTM32" -> {
						return utm32();
					}
					case "ETRS89_UTM33" -> {
						return utm33();
					}
				}
			}
		}

		return new CrsId(-1, id);
	}

	private static boolean isPart(char c) {
		return !Character.isWhitespace(c) && c != ':' && c != ',' && c != '*';
	}

	private static OptionalInt eatInt(StringBuilder buff) {
		if (buff.isEmpty()) return OptionalInt.empty();
		var s = buff.toString();
		buff.setLength(0);
		try {
			int i = Integer.parseInt(s);
			return OptionalInt.of(i);
		} catch (NumberFormatException e) {
			return OptionalInt.empty();
		}
	}
}
