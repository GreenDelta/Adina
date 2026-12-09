package com.greendelta.bioheating.config;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;

@Configuration
@EnableWebSecurity
public class AuthConfig {

	private final ObjectMapper json;

	public AuthConfig(ObjectMapper json) {
		this.json = json;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(
		HttpSecurity http,
		AuthenticationConfiguration authConfig
	) {
		var authMan = authConfig.getAuthenticationManager();
		var authFilter = new AuthFilter(authMan, json);
		authFilter.setFilterProcessesUrl("/api/users/login");

		http
			.csrf(AbstractHttpConfigurer::disable)
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint((req, resp, err) ->
					resp.sendError(HttpServletResponse.SC_UNAUTHORIZED)
				)
				.accessDeniedHandler((req, resp, err) ->
					resp.sendError(HttpServletResponse.SC_FORBIDDEN)
				)
			)
			.sessionManagement(session ->
				session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
			)
			.securityContext(ctx -> ctx.requireExplicitSave(false))
			//.rememberMe(conf -> conf.rememberMeServices(rememberMeServices).tokenValiditySeconds(60 * 60 * 24))

			.securityMatcher("/**")
			.authorizeHttpRequests(authorize ->
				authorize
					.requestMatchers("/api/users/login", "/api/users/logout")
					.permitAll()
					.requestMatchers(HttpMethod.GET, "/api/version")
					.permitAll()
					.requestMatchers(HttpMethod.GET, "/api/users")
					.hasRole("ADMIN")
					.requestMatchers(HttpMethod.POST, "/api/users")
					.hasRole("ADMIN")
					.requestMatchers("/api/**")
					.authenticated()
					.anyRequest()
					.permitAll()
			)
			.addFilterBefore(authFilter, UsernamePasswordAuthenticationFilter.class)
			.logout(logout ->
				logout
					.logoutUrl("/api/users/logout")
					.addLogoutHandler(new SecurityContextLogoutHandler())
					.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler())
			);
		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
