package com.claosgh.income.dto;

import java.time.LocalDate;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(example = """
		{"title":"12월 급여","amount":3000000,"receivedDate":"2026-12-25",
		 "categoryId":10,"paymentMethodId":2,"memo":"세후 입금액"}
		""")
public record IncomeRequest(
		@NotBlank(message = "수입 내용을 입력해 주세요.") @Size(max = 255) String title,
		@NotNull @Positive(message = "수입 금액은 1원 이상이어야 합니다.") Long amount,
		@Schema(description = "입금일") @NotNull LocalDate receivedDate,
		@Schema(description = "수입 카테고리 ID") @NotNull @Positive Long categoryId,
		@Schema(description = "입금 수단 ID. 현금(CASH) 또는 계좌이체(TRANSFER)만 가능하며 생략할 수 있습니다.")
		@Positive Long paymentMethodId,
		String memo) {
}
