package com.greendelta.bioheating.services;

import java.util.function.Function;

import org.openlca.commons.Res;

/// Error codes that are returned to the client. The client translates these
/// codes into messages of the user's language (see `errors` in the UI
/// translation files). When adding a code here, also add its translations
/// there.
public enum ErrorCode {

	// general
	NOT_AUTHENTICATED,
	ACCESS_DENIED,
	ADMIN_REQUIRED,
	TASK_NOT_FOUND,
	TASK_FAILED,
	TOO_MANY_TASKS,
	TASK_ALREADY_RUNNING,

	// users
	USER_NOT_FOUND,
	INVALID_USER_DATA,
	USER_NAME_EXISTS,
	LAST_ADMIN,
	ADMIN_NOT_DELETABLE,
	UNSUPPORTED_LANGUAGE,

	// projects
	PROJECT_NOT_FOUND,
	PROJECT_LOAD_FAILED,
	PROJECT_SAVE_FAILED,
	PROJECT_DELETE_FAILED,
	PROJECT_IMPORT_FAILED,
	PROJECT_UPDATE_FAILED,
	PROJECT_COPY_FAILED,
	NO_UPDATE_SELECTED,
	UPLOAD_FAILED,
	UPLOAD_TOO_LARGE,
	NO_VALID_FILES,
	TOO_MANY_PROJECTS,
	PROJECT_AREA_TOO_LARGE,

	// building estimation
	INVALID_BUILDING_DATA,
	NO_CLIMATE_REGION,
	BUILDING_NOT_HEATED,
	BUILDING_TYPE_NOT_ESTIMABLE,
	ESTIMATION_FAILED,

	// solutions & exports
	SOLUTION_NOT_FOUND,
	SOLUTION_IMAGE_NOT_FOUND,
	CALCULATION_FAILED,
	TOO_MANY_BUILDINGS,
	EXPORT_FAILED;

	/// Creates a failed result with this error code and technical details.
	public <T> Coded<T> fail(String details) {
		return Coded.error(this, details);
	}

	/// Converts the given result: its value is returned, and an error gets
	/// this error code with the error message as technical details.
	public <T> Coded<T> wrap(Res<T> res) {
		return res.isError()
			? Coded.error(this, res.error())
			: Coded.ok(res.value());
	}

	/// The JSON body of an error response: a code that the client translates
	/// and optional technical details (English) for logging and debugging.
	public record ApiError(ErrorCode code, String details) {
	}

	/// A result that carries an error code in case of an error.
	public record Coded<T>(T value, ErrorCode error, String details) {

		public static <T> Coded<T> ok(T value) {
			return new Coded<>(value, null, null);
		}

		public static <T> Coded<T> error(ErrorCode code, String details) {
			return new Coded<>(null, code, details);
		}

		public boolean isError() {
			return error != null;
		}

		/// Returns the error of this result as result of another type.
		public <R> Coded<R> castError() {
			return Coded.error(error, details);
		}

		/// Converts the value of this result; an error is returned as it is.
		public <R> Coded<R> map(Function<T, R> fn) {
			return isError() ? castError() : Coded.ok(fn.apply(value));
		}

		public ApiError apiError() {
			return new ApiError(error, details);
		}
	}
}
