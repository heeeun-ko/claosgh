package com.claosgh.global.dto;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderRequest(
		@Schema(description = "숨긴 항목을 제외한 사용 중인 모든 ID를 원하는 순서로 한 번씩 보냅니다.", example = "[3, 1, 2]")
		@NotEmpty(message = "순서를 변경할 항목이 필요합니다.")
		List<@NotNull @Positive Long> ids) {
}
