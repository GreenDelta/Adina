package com.greendelta.bioheating.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

import org.openlca.commons.Copyable;

@Entity
@Table(name = "tbl_maps")
public class GeoMap extends BaseEntity implements Copyable<GeoMap> {

	@Column(name = "crs")
	private String crs;

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "f_map")
	private final List<Building> buildings = new ArrayList<>();

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "f_map")
	private final List<Street> streets = new ArrayList<>();

	public String crs() {
		return crs;
	}

	public GeoMap crs(String crs) {
		this.crs = crs;
		return this;
	}

	public List<Building> buildings() {
		return buildings;
	}

	public List<Street> streets() {
		return streets;
	}

	@Override
	public GeoMap copy() {
		var copy = new GeoMap().crs(crs);
		for (var b : buildings) {
			copy.buildings.add(b.copy());
		}
		for (var s : streets) {
			copy.streets.add(s.copy());
		}
		return copy;
	}
}
