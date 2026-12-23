package com.claosgh.global.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ActiveRequest(
		@Schema(description = "false로 숨기고 true로 다시 표시합니다.", example = "false")
		@NotNull(message = "사용 여부를 입력해 주세요.") Boolean active) {
}
