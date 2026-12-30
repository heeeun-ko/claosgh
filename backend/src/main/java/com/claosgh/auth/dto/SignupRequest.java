package com.claosgh.auth.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
		@Schema(example = "new@example.com")
		@NotBlank @Email @Size(max = 255) String email,
		@Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
		@NotBlank @Size(min = 8, message = "비밀번호는 8자 이상 입력해 주세요.") String password,
		@Schema(example = "홍길동")
		@NotBlank @Size(max = 255) String name,
		@Schema(description = "생일 (선택)", example = "1995-03-20") LocalDate birthday) {

	public SignupRequest {
		email = email == null ? null : email.strip();
		name = name == null ? null : name.strip();
	}

	@Override
	public String toString() {
		return "SignupRequest[credentials protected]";
	}
}
