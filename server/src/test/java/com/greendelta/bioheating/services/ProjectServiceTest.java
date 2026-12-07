package com.greendelta.bioheating.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.greendelta.bioheating.model.Project;

class ProjectServiceTest {

	@Test
	void sortsProjectsByNameInNaturalOrder() {
		var sorted = Stream.of(
				project(1, "Project 10"),
				project(2, "project 2"),
				project(3, "Zeven"),
				project(4, "Project 2 (copy)"),
				project(5, "Aachen"),
				project(6, null))
			.sorted(ProjectService.BY_NAME)
			.map(Project::id)
			.toList();
		assertEquals(List.of(6L, 5L, 2L, 4L, 1L, 3L), sorted);
	}

	@Test
	void sortsProjectsWithTheSameNameById() {
		var sorted = Stream.of(
				project(3, "Project"),
				project(1, "Project"),
				project(2, "Project"))
			.sorted(ProjectService.BY_NAME)
			.map(Project::id)
			.toList();
		assertEquals(List.of(1L, 2L, 3L), sorted);
	}

	private static Project project(long id, String name) {
		var project = new Project().name(name);
		project.id(id);
		return project;
	}
}
