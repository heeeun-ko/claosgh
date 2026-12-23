package com.claosgh.category.dto;

import com.claosgh.category.CategoryType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import static com.claosgh.global.DomainChecks.requireField;

public record CategoryRequest(
		@Schema(description = "지출 유형만 지원하며 생략할 수 있습니다.", type = "string", allowableValues = "EXPENSE", example = "EXPENSE")
		CategoryType type,
		@Schema(example = "운동")
		@NotBlank(message = "카테고리 이름을 입력해 주세요.") @Size(max = 255) String name,
		@Schema(example = "#22C55E")
		@NotNull @Pattern(regexp = "#[0-9A-Fa-f]{6}", message = "#RRGGBB 형식으로 입력해 주세요.") String color,
		@Schema(description = "등록 시 생략하면 맨 뒤에 추가합니다. 수정 시 필수입니다.", example = "10")
		Integer sortOrder) {

	public void requireExpenseType() {
		requireField(type == null || type == CategoryType.EXPENSE, "type", "지출 카테고리만 설정할 수 있습니다.");
	}
}
