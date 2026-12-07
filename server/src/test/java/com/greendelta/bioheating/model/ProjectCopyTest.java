package com.greendelta.bioheating.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;

class ProjectCopyTest {

	@Test
	void copiesAllBuildingFields() {
		var building = filled(new Building());
		building.id(42);
		var copy = building.copy();
		assertEquals(0, copy.id());
		assertSameValues(building, copy);
	}

	@Test
	void copiesAllStreetFields() {
		var street = filled(new Street());
		street.id(42);
		var copy = street.copy();
		assertEquals(0, copy.id());
		assertSameValues(street, copy);
	}

	@Test
	void copiesTheProjectWithItsMap() {
		var user = new User();
		user.id(1);
		var region = new ClimateRegion();
		region.id(2);

		var map = new GeoMap().crs("EPSG:25832");
		map.id(3);
		map.buildings().add(filled(new Building()));
		map.buildings().add(filled(new Building()).name("second"));
		map.streets().add(filled(new Street()));

		var project = new Project()
			.name("project")
			.description("description")
			.user(user)
			.climateRegion(region)
			.map(map);
		project.id(4);

		var copy = project.copy();
		assertEquals(0, copy.id());
		assertEquals("project", copy.name());
		assertEquals("description", copy.description());

		// the user and climate region are shared, the map is copied
		assertSame(user, copy.user());
		assertSame(region, copy.climateRegion());
		assertNotSame(map, copy.map());
		assertEquals(0, copy.map().id());
		assertEquals("EPSG:25832", copy.map().crs());

		assertEquals(2, copy.map().buildings().size());
		for (int i = 0; i < 2; i++) {
			var origin = map.buildings().get(i);
			var building = copy.map().buildings().get(i);
			assertNotSame(origin, building);
			assertSameValues(origin, building);
		}
		assertEquals(1, copy.map().streets().size());
		assertNotSame(map.streets().getFirst(), copy.map().streets().getFirst());
		assertSameValues(map.streets().getFirst(), copy.map().streets().getFirst());
	}

	@Test
	void copiesProjectWithoutMap() {
		var copy = new Project().name("project").copy();
		assertEquals("project", copy.name());
		assertNull(copy.map());
	}

	/// Sets every field of the entity to a non-default value, so that a field
	/// that is missing in a `copy` method is detected.
	private static <T> T filled(T entity) {
		int i = 0;
		for (var field : fieldsOf(entity)) {
			i++;
			var type = field.getType();
			Object value;
			if (type == String.class) {
				value = field.getName() + i;
			} else if (type == double.class) {
				value = i + 0.5;
			} else if (type == long.class) {
				value = (long) i;
			} else if (type == boolean.class) {
				value = true;
			} else if (type.isEnum()) {
				var constants = type.getEnumConstants();
				value = constants[constants.length - 1];
			} else if (type == Coordinate[].class) {
				value = new Coordinate[] {
					new Coordinate(i, i + 1, 0),
					new Coordinate(i + 2, i + 3, 0),
				};
			} else {
				fail("no test value for field " + field);
				return entity;
			}
			try {
				field.set(entity, value);
			} catch (IllegalAccessException e) {
				fail("could not set field " + field, e);
			}
		}
		return entity;
	}

	private static void assertSameValues(Object origin, Object copy) {
		for (var field : fieldsOf(origin)) {
			try {
				var expected = field.get(origin);
				var actual = field.get(copy);
				if (expected instanceof Coordinate[] coordinates) {
					// coordinates are mutable and must be copied
					assertNotSame(expected, actual, field.getName());
					assertArrayEquals(
						coordinates, (Coordinate[]) actual, field.getName());
					for (int i = 0; i < coordinates.length; i++) {
						assertNotSame(
							coordinates[i], ((Coordinate[]) actual)[i], field.getName());
					}
				} else {
					assertEquals(expected, actual, field.getName());
				}
			} catch (IllegalAccessException e) {
				fail("could not read field " + field, e);
			}
		}
	}

	/// The fields that are declared in the class of the entity; so without
	/// the ID of the base class, which is not copied.
	private static List<Field> fieldsOf(Object entity) {
		var fields = new ArrayList<Field>();
		for (var field : entity.getClass().getDeclaredFields()) {
			if (Modifier.isStatic(field.getModifiers())) continue;
			field.setAccessible(true);
			fields.add(field);
		}
		return fields;
	}
}
