package com.claosgh.expense.dto;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import com.claosgh.global.error.InvalidFieldException;
import com.fasterxml.jackson.annotation.JsonSetter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import static com.claosgh.global.DomainChecks.requireField;

@Schema(example = """
		{"title":"노트북","amount":1200000,"usedDate":"2026-12-20","categoryId":4,"paymentMethodId":3,
		 "installmentMonths":3,"performanceExcluded":false,"personIds":[],"memo":null}
		""")
public record ExpenseRequest(
		@NotBlank(message = "지출 내용을 입력해 주세요.") @Size(max = 255) String title,
		@NotNull @Positive(message = "결제 금액은 1원 이상이어야 합니다.") Long amount,
		@NotNull LocalDate usedDate,
		@NotNull @Positive Long categoryId,
		@Schema(description = "생략하면 결제수단을 지정하지 않습니다.") @Positive Long paymentMethodId,
		@Schema(description = "신용카드만 할부 가능", defaultValue = "1", minimum = "1", maximum = "36")
		Integer installmentMonths,
		@Schema(description = "카드 실적에서 제외할지 여부", defaultValue = "false") Boolean performanceExcluded,
		@Schema(description = "함께 쓴 사람 ID 목록. 중복 없이 입력하세요.") List<@NotNull @Positive Long> personIds,
		String memo) {

	public ExpenseRequest {
		installmentMonths = installmentMonths == null ? 1 : installmentMonths;
		performanceExcluded = Boolean.TRUE.equals(performanceExcluded);
		personIds = personIds == null ? List.of() : personIds;
	}

	public void requireUniquePersons() {
		requireField(new HashSet<>(personIds).size() == personIds.size(), "personIds", "같은 사람은 한 번만 선택해 주세요.");
	}

	@Schema(hidden = true)
	@JsonSetter("myAmount")
	void rejectMyAmount(Object ignored) {
		throw new InvalidFieldException("myAmount", "내 몫은 서버에서 계산합니다.");
	}
}
