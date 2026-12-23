package com.claosgh.auth;

import java.time.LocalDate;

import com.claosgh.user.User;

public record UserResponse(long id, String email, String name, LocalDate birthday) {

	static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getBirthday());
	}
}
