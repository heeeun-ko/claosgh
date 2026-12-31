package com.claosgh.category.dto;

import com.claosgh.category.CategoryType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
		@Schema(description = "수입은 INCOME을 지정합니다. 생략하면 EXPENSE입니다. 유형 변경은 지원하지 않습니다.", example = "EXPENSE")
		CategoryType type,
		@Schema(example = "운동") @NotBlank(message = "카테고리 이름을 입력해 주세요.") @Size(max = 255)
		String name,
		@Schema(example = "#22C55E") @NotNull @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "#RRGGBB 형식으로 입력해 주세요.")
		String color,
		@Schema(description = "등록 시 생략하면 맨 뒤에 추가합니다. 수정 시 필수입니다.", example = "10")
		Integer sortOrder
) {

	public CategoryRequest {
		if (type == null) {
			type = CategoryType.EXPENSE;
		}
	}
}
