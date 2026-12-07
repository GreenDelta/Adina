package com.greendelta.bioheating.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.openlca.commons.Res;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Entity
@Table(name = "tbl_users")
public class User extends BaseEntity {

	@Column(name = "username")
	private String name;

	@Column(name = "password")
	private String password;

	@Column(name = "full_name")
	private String fullName;

	@Enumerated(EnumType.STRING)
	@Column(name = "user_type")
	private UserType type;

	/// The selected UI language of the user (`en` or `de`). If this is `null`,
	/// the user has not selected a language yet and the UI uses German when it
	/// is the language of the browser, otherwise English.
	@Column(name = "language")
	private String language;

	public String name() {
		return name;
	}

	public User name(String name) {
		this.name = name;
		return this;
	}

	public String password() {
		return password;
	}

	public User password(String password) {
		this.password = password;
		return this;
	}

	public String fullName() {
		return fullName;
	}

	public User fullName(String fullName) {
		this.fullName = fullName;
		return this;
	}

	public UserType type() {
		return type != null ? type : UserType.STARTER;
	}

	public User type(UserType type) {
		this.type = type;
		return this;
	}

	public boolean isAdmin() {
		return type == UserType.ADMIN;
	}

	public String language() {
		return language;
	}

	public User language(String language) {
		this.language = language;
		return this;
	}

	public static Res<String> hashPassword(String pw) {
		if (pw == null || pw.isBlank()) return Res.error(
			"invalid password provided"
		);
		var hash = new BCryptPasswordEncoder().encode(pw);
		return Res.ok(hash);
	}
}
