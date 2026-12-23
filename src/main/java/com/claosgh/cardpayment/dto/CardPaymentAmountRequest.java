package com.claosgh.cardpayment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CardPaymentAmountRequest(
		@Schema(description = "이자 등을 포함한 이번 회차의 전체 금액(원)", example = "405000")
		@NotNull @Positive(message = "회차 금액은 1원 이상이어야 합니다.") Long amount) {
}
