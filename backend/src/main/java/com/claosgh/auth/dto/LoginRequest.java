package com.claosgh.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
		@Schema(description = "로그인 이메일", example = "user@example.com") @NotBlank @Email String email,
		@Schema(description = "로그인 비밀번호", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY,
				example = "비밀번호를 입력하세요") @NotBlank String password) {

	@Override
	public String toString() {
		return "LoginRequest[credentials protected]";
	}
}
