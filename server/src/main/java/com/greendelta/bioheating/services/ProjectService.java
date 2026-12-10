package com.greendelta.bioheating.services;

import com.greendelta.bioheating.model.Database;
import com.greendelta.bioheating.model.Project;
import com.greendelta.bioheating.model.Solution;
import com.greendelta.bioheating.model.User;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.openlca.commons.Res;
import org.openlca.commons.Strings;
import org.springframework.stereotype.Service;

@Service
public class ProjectService {

	/// Orders projects by name in natural order; projects with the same name
	/// are ordered by ID, so that the order is stable.
	static final Comparator<Project> BY_NAME = Comparator
		.<Project, String>comparing(Project::name, Strings::compareNatural)
		.thenComparingLong(Project::id);

	private final Database db;

	public ProjectService(Database db) {
		this.db = db;
	}

	public List<Project> getProjects(User user) {
		if (user == null) return List.of();
		return db
			.getAll(Project.class)
			.stream()
			.filter(p -> Objects.equals(p.user(), user))
			.sorted(BY_NAME)
			.toList();
	}

	public Optional<Project> getProject(User user, long id) {
		if (user == null) return Optional.empty();
		var p = db.getForId(Project.class, id);
		return p != null && Objects.equals(user, p.user())
			? Optional.of(p)
			: Optional.empty();
	}

	/// Deletes the project with its solutions.
	public Res<Void> delete(Project project) {
		if (project == null)
			return Res.error("no project given");
		try {
			for (var s : db.getAll(Solution.class)) {
				if (project.equals(s.project())) {
					db.delete(s);
				}
			}
			db.delete(project);
			return Res.ok();
		} catch (Exception e) {
			return Res.error("failed to delete project", e);
		}
	}

	/// Stores a copy of the given project under the given name.
	public Res<Project> copy(Project project, String name) {
		if (project == null) return Res.error("no project given");
		try {
			var copy = project.copy();
			if (name != null && !name.isBlank()) {
				copy.name(name.strip());
			}
			return Res.ok(db.insert(copy));
		} catch (Exception e) {
			return Res.error("failed to copy project", e);
		}
	}

	public Res<Project> updateProject(Project project) {
		if (project == null) return Res.error("project is null");
		try {
			db.update(project);
			return Res.ok(project);
		} catch (Exception e) {
			return Res.error("failed to save project", e);
		}
	}
}
