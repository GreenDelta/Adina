package com.greendelta.bioheating.model;

/// The type of user. It defines the limits of the user, see the
/// `app.limits.*` settings; admins have no limits and can manage users.
public enum UserType {
	STARTER,
	ADVANCED,
	PROFESSIONAL,
	ADMIN,
}
