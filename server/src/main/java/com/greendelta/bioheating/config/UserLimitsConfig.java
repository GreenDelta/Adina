package com.greendelta.bioheating.config;

import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.greendelta.bioheating.model.User;
import com.greendelta.bioheating.services.UserLimits;

/// The limits of the user types as configured in the `app.limits.*` settings,
/// see the README.md. Admins have no limits.
@ConfigurationProperties("app.limits")
public record UserLimitsConfig(
	UserLimits starter,
	UserLimits advanced,
	UserLimits professional
) {

	public UserLimitsConfig {
		Objects.requireNonNull(starter, "app.limits.starter.* is not set");
		Objects.requireNonNull(advanced, "app.limits.advanced.* is not set");
		Objects.requireNonNull(professional, "app.limits.professional.* is not set");
	}

	public UserLimits of(User user) {
		return switch (user.type()) {
			case STARTER -> starter;
			case ADVANCED -> advanced;
			case PROFESSIONAL -> professional;
			case ADMIN -> UserLimits.NONE;
		};
	}
}
