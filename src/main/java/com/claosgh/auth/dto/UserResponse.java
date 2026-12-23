package com.claosgh.auth.dto;

import java.time.LocalDate;

import com.claosgh.user.User;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":1,"email":"user@example.com","name":"홍길동","birthday":null}
		""")
public record UserResponse(long id, String email, String name, LocalDate birthday) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getBirthday());
	}
}
