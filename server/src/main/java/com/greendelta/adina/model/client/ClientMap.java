package com.greendelta.adina.model.client;

import com.greendelta.adina.io.CoordinateTransformer;
import com.greendelta.adina.model.GeoMap;
import java.util.ArrayList;
import java.util.List;
import org.openlca.commons.Res;

public record ClientMap(List<GeoFeature> features) {
	public static Res<ClientMap> of(GeoMap map) {
		var res = CoordinateTransformer.toWgs84From(map);
		if (res.isError()) return res.wrapError(
			"failed to create transformer for map CRS"
		);
		var wgs84 = res.value();

		var features = new ArrayList<GeoFeature>(
			map.buildings().size() + map.streets().size()
		);
		for (var b : map.buildings()) {
			var f = GeoFeature.of(b, wgs84);
			if (!f.isError()) {
				features.add(f.value());
			}
		}

		for (var s : map.streets()) {
			var f = GeoFeature.of(s, wgs84);
			if (!f.isError()) {
				features.add(f.value());
			}
		}

		return Res.ok(new ClientMap(features));
	}
}
