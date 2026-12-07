package com.greendelta.bioheating.model;

import org.openlca.commons.Copyable;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_projects")
public class Project extends BaseEntity implements Copyable<Project> {

	@Column(name = "name")
	private String name;

	@Column(name = "description")
	private String description;

	@OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "f_map")
	private GeoMap map;

	@ManyToOne
	@JoinColumn(name = "f_user")
	private User user;

	@ManyToOne
	@JoinColumn(name = "f_climate_region")
	private ClimateRegion climateRegion;

	public String name() {
		return name;
	}

	public Project name(String name) {
		this.name = name;
		return this;
	}

	public String description() {
		return description;
	}

	public Project description(String description) {
		this.description = description;
		return this;
	}

	public User user() {
		return user;
	}

	public Project user(User user) {
		this.user = user;
		return this;
	}

	public GeoMap map() {
		return map;
	}

	public Project map(GeoMap map) {
		this.map = map;
		return this;
	}

	public ClimateRegion climateRegion() {
		return climateRegion;
	}

	public Project climateRegion(ClimateRegion climateRegion) {
		this.climateRegion = climateRegion;
		return this;
	}

	@Override
	public Project copy() {
		return new Project()
			.name(name)
			.description(description)
			.user(user)
			.climateRegion(climateRegion)
			.map(map != null ? map.copy() : null);
	}

	@Override
	public String toString() {
		return "Project [id=" + id() + ", name=" + name + "]";
	}
}
