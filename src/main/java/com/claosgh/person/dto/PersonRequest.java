package com.claosgh.person.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PersonRequest(
		@Schema(example = "친구") @NotBlank(message = "이름을 입력해 주세요.") @Size(max = 255) String name) {
}
