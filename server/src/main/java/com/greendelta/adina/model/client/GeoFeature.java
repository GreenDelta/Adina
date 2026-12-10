package com.greendelta.adina.model.client;

import com.greendelta.adina.io.CoordinateTransformer;
import com.greendelta.adina.model.Building;
import com.greendelta.adina.model.Street;

import java.util.HashMap;
import java.util.Map;

import org.openlca.commons.Res;

public record GeoFeature(
	String type,
	Geometry geometry,
	Map<String, Object> properties
) {

	static Res<GeoFeature> of(Building b, CoordinateTransformer wgs84) {
		if (b == null || wgs84 == null) return Res.error(
			"no building or coordinate transformer"
		);
		var cs = wgs84.transform(b.coordinates());
		if (cs.isError()) return cs.wrapError(
			"failed to project coordinates of building: " + b
		);
		var polygon = Geometry.polygonOf(cs.value());
		var props = new HashMap<String, Object>();
		props.put("@type", "building");
		props.put("id", b.id());
		props.put("name", b.name());
		props.put("roofType", b.roofType());
		props.put("functionCode", b.functionCode());
		props.put("functionLabel", b.functionLabel());
		props.put("type", b.type());
		props.put("constructionAge", b.constructionAge());
		props.put("height", b.height());
		props.put("groundArea", b.groundArea());
		props.put("country", b.country());
		props.put("locality", b.locality());
		props.put("postalCode", b.postalCode());
		props.put("street", b.street());
		props.put("streetNumber", b.streetNumber());
		props.put("heatDemand", b.heatDemand());
		props.put("peakLoad", b.peakLoad());
		props.put("warmWaterFraction", b.warmWaterFraction());
		props.put("isHeated", b.isHeated());
		props.put("isSupplyCenter", b.isSupplyCenter());
		props.put("isIncluded", b.isIncluded());
		return Res.ok(new GeoFeature("Feature", polygon, props));
	}

	static Res<GeoFeature> of(Street s, CoordinateTransformer wgs84) {
		if (s == null || wgs84 == null) return Res.error(
			"no street or coordinate transformer"
		);
		var cs = wgs84.transform(s.coordinates());
		if (cs.isError()) return cs.wrapError(
			"failed to project coordinates of street: " + s
		);
		var line = Geometry.lineOf(cs.value());
		var props = new HashMap<String, Object>();
		props.put("@type", "street");
		props.put("id", s.id());
		props.put("name", s.name());
		props.put("isExcluded", s.isExcluded());
		return Res.ok(new GeoFeature("Feature", line, props));
	}

	public boolean isBuilding() {
		return properties != null
			&& "building".equals(properties.get("@type"));
	}

	public boolean isStreet() {
		return properties != null
			&& "street".equals(properties.get("@type"));
	}

	public long id() {
		if (properties == null) return 0;
		return properties.get("id") instanceof Number num
			? num.longValue()
			: 0;
	}

	public void applyOn(Building building) {
		PropertyPatch.of(this).applyOn(building);
	}

}
