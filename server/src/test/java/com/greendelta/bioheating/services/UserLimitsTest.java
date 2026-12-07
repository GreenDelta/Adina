package com.greendelta.bioheating.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.greendelta.bioheating.model.Building;
import com.greendelta.bioheating.model.GeoMap;
import com.greendelta.bioheating.model.Project;

class UserLimitsTest {

	@Test
	void countsHeatedBuildingsThatAreConnected() {
		// 2 connected, heated buildings and others that do not count
		var project = projectWith(2);
		var buildings = project.map().buildings();
		buildings.add(new Building().isHeated(true).isIncluded(false));
		buildings.add(new Building().isHeated(false).isIncluded(true));
		buildings.add(new Building().isSupplyCenter(true));

		assertTrue(new UserLimits(2, null, null).allowsBuildingsOf(project));
		assertFalse(new UserLimits(1, null, null).allowsBuildingsOf(project));
	}

	@Test
	void checksTheLimits() {
		var limits = new UserLimits(50, 5, 20);
		assertTrue(limits.allowsBuildingsOf(projectWith(50)));
		assertFalse(limits.allowsBuildingsOf(projectWith(51)));
		assertTrue(limits.allowsBuildingsOf(new Project()));
		assertTrue(limits.allowsProjects(5));
		assertFalse(limits.allowsProjects(6));
		assertEquals(20L * 1024 * 1024, limits.maxUploadBytes());
	}

	@Test
	void adminsHaveNoLimits() {
		var none = UserLimits.NONE;
		assertTrue(none.allowsBuildingsOf(projectWith(1000)));
		assertTrue(none.allowsProjects(Integer.MAX_VALUE));
		assertEquals(-1, none.maxUploadBytes());
	}

	/// A project with the given number of connected, heated buildings.
	private static Project projectWith(int buildings) {
		var map = new GeoMap();
		for (int i = 0; i < buildings; i++) {
			map.buildings().add(new Building().isHeated(true).isIncluded(true));
		}
		return new Project().map(map);
	}
}
