package com.greendelta.adina.model.client;

import com.greendelta.adina.model.Building;
import com.greendelta.adina.model.BuildingType;
import com.greendelta.adina.model.ConstructionAge;
import com.greendelta.adina.model.RoofType;
import com.greendelta.adina.model.Street;

import java.util.Map;
import java.util.function.DoubleFunction;
import java.util.function.Function;

record PropertyPatch(Map<String, Object> properties) {

	static PropertyPatch of(GeoFeature f) {
		return f != null && f.properties() != null
			? new PropertyPatch(f.properties())
			: new PropertyPatch(Map.of());
	}

	void applyOn(Building b) {
		if (b == null) 	return;

		setString("name", b::name);
		setRoofType(b::roofType);
		setString("functionCode", b::functionCode);
		setString("functionLabel", b::functionLabel);

		setBuildingType(b::type);
		setConstructionAge(b::constructionAge);
		setDouble("height", b::height);
		setDouble("groundArea", b::groundArea);

		setString("country", b::country);
		setString("locality", b::locality);
		setString("postalCode", b::postalCode);
		setString("street", b::street);
		setString("streetNumber", b::streetNumber);

		setDouble("heatDemand", b::heatDemand);
		setDouble("peakLoad", b::peakLoad);
		setDouble("warmWaterFraction", b::warmWaterFraction);
		setBool("isHeated", b::isHeated);
		setBool("isSupplyCenter", b::isSupplyCenter);
		setBool("isIncluded", b::isIncluded);

		if (b.isSupplyCenter()) {
			b.isHeated(false);
			b.isIncluded(false);
		}
	}

	void applyOn(Street s) {
		if (s == null) return;
		setString("name", s::name);
		setBool("isExcluded", s::isExcluded);
	}

	private void setString(String key, Function<String, ?> setter) {
		var value = properties.get(key) instanceof String s ? s : null;
		if (value != null) {
			setter.apply(value);
		}
	}

	private void setDouble(String key, DoubleFunction<?> setter) {
		if (properties.get(key) instanceof Number num) {
			setter.apply(num.doubleValue());
		}
	}

	private void setBool(String key, Function<Boolean, ?>setter) {
		if (properties.get(key) instanceof Boolean b) {
			setter.apply(b);
		}
	}

	private void setBuildingType(Function<BuildingType, ?> setter) {
		var type = getEnum("type", BuildingType.class);
		if (type != null) {
			setter.apply(type);
		}
	}

	private void setRoofType(Function<RoofType, ?> setter) {
		var roofType = getEnum("roofType", RoofType.class);
		if (roofType != null) {
			setter.apply(roofType);
		}
	}

	private void setConstructionAge(Function<ConstructionAge, ?> setter) {
		var age = getEnum("constructionAge", ConstructionAge.class);
		if (age != null) {
			setter.apply(age);
		}
	}

	private <T extends Enum<T>> T getEnum(String key, Class<T> type) {
		var value = properties.get(key);
		if (type.isInstance(value)) {
			return type.cast(value);
		}
		if (value instanceof String s) {
			try {
				return Enum.valueOf(type, s);
			} catch (IllegalArgumentException e) {
				return null;
			}
		}
		return null;
	}

}
