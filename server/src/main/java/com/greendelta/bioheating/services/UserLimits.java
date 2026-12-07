package com.greendelta.bioheating.services;

import com.greendelta.bioheating.model.Project;

/// The limits of a user; a value of `null` means that there is no limit.
///
/// @param buildings the maximum number of connected, heated buildings in a
///                  network calculation
/// @param projects  the maximum number of projects of the user
/// @param uploadMb  the maximum size of the uploaded files of a request in
///                  megabytes; for ZIP archives, this is the unpacked size
public record UserLimits(Integer buildings, Integer projects, Integer uploadMb) {

	public static final UserLimits NONE = new UserLimits(null, null, null);

	/// Returns true when the number of heated buildings of the project that
	/// are connected to the network is within the limit.
	public boolean allowsBuildingsOf(Project project) {
		if (buildings == null) return true;
		if (project == null || project.map() == null) return true;
		int count = 0;
		for (var b : project.map().buildings()) {
			if (b.isHeated() && b.isIncluded()) {
				count++;
			}
		}
		return count <= buildings;
	}

	public boolean allowsProjects(int count) {
		return projects == null || count <= projects;
	}

	/// The maximum upload size in bytes, or `-1` when there is no limit.
	public long maxUploadBytes() {
		return uploadMb == null ? -1 : uploadMb * 1024L * 1024L;
	}
}
