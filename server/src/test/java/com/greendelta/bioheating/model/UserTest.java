package com.greendelta.bioheating.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UserTest {

	@Test
	void usersWithoutTypeAreStarters() {
		var user = new User();
		assertEquals(UserType.STARTER, user.type());
		assertFalse(user.isAdmin());
	}

	@Test
	void onlyUsersOfTypeAdminAreAdmins() {
		for (var type : UserType.values()) {
			var user = new User().type(type);
			assertEquals(type, user.type());
			assertEquals(type == UserType.ADMIN, user.isAdmin());
		}
		assertTrue(new User().type(UserType.ADMIN).isAdmin());
	}
}
