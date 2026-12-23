package com.claosgh.cardpayment;

import java.time.YearMonth;

import com.claosgh.cardpayment.dto.CardPaymentAmountRequest;
import com.claosgh.cardpayment.dto.CardPaymentResponse;
import com.claosgh.cardpayment.dto.MonthlyCardPaymentsResponse;
import com.claosgh.global.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "카드값")
@RestController
@RequestMapping("/api/card-payments")
@RequiredArgsConstructor
public class CardPaymentController {

	private final CardPaymentService payments;

	@Operation(summary = "월별 카드값 조회", description = """
			결제 예정일 기준으로 해당 월의 회차 내역과 합계를 조회합니다. 결제수단 ID를 생략하면 모든 카드를 포함합니다.
			""")
	@GetMapping
	MonthlyCardPaymentsResponse monthly(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "결제 예정 월 (YYYY-MM)", example = "2027-01", schema = @Schema(type = "string"))
			@RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
			@Parameter(description = "결제수단 ID") @RequestParam(required = false) Long paymentMethodId) {
		return payments.monthly(user.getUserId(), month, paymentMethodId);
	}

	@Operation(summary = "회차 금액 수정", description = """
			지출 응답의 cardPayments 또는 월별 카드값의 payments에서 회차 ID를 확인하세요.
			해당 회차의 금액만 변경하며 지출 금액이나 다른 회차에는 영향을 주지 않습니다.
			""")
	@PatchMapping("/{id}")
	CardPaymentResponse changeAmount(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "결제 회차 ID") @PathVariable long id,
			@Valid @RequestBody CardPaymentAmountRequest request) {
		return payments.changeAmount(user.getUserId(), id, request.amount());
	}
}
