package com.greendelta.bioheating.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.greendelta.bioheating.model.User;
import com.greendelta.bioheating.model.UserType;
import com.greendelta.bioheating.services.UserLimits;

class UserLimitsConfigTest {

	@EnableConfigurationProperties(UserLimitsConfig.class)
	static class Config {
	}

	/// Loads the limits from the application.properties in a Spring context,
	/// like the application does.
	private static UserLimitsConfig defaults() {
		var limits = new UserLimitsConfig[1];
		new ApplicationContextRunner()
			.withInitializer(new ConfigDataApplicationContextInitializer())
			.withUserConfiguration(Config.class)
			.run(context -> limits[0] = context.getBean(UserLimitsConfig.class));
		return limits[0];
	}

	@Test
	void bindsTheLimitsOfTheUserTypes() {
		var limits = defaults();
		assertEquals(new UserLimits(50, 5, 20), limits.starter());
		assertEquals(new UserLimits(100, 10, 50), limits.advanced());
		assertEquals(new UserLimits(500, 20, 100), limits.professional());
	}

	@Test
	void selectsTheLimitsByUserType() {
		var limits = defaults();
		assertSame(limits.starter(), limits.of(new User()));
		assertSame(
			limits.advanced(), limits.of(new User().type(UserType.ADVANCED)));
		assertSame(
			limits.professional(),
			limits.of(new User().type(UserType.PROFESSIONAL)));
		assertSame(UserLimits.NONE, limits.of(new User().type(UserType.ADMIN)));
	}
}
