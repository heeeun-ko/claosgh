package com.claosgh.paymentmethod.dto;

import com.claosgh.paymentmethod.AnnualFee;
import com.claosgh.paymentmethod.PaymentCycle;
import com.claosgh.paymentmethod.PaymentMethodType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(example = PaymentMethodRequest.CREDIT_EXAMPLE)
public record PaymentMethodRequest(
		@NotBlank(message = "결제수단 이름을 입력해 주세요.") @Size(max = 255) String name,
		@Schema(description = "등록 시 필수이며 등록 후에는 변경할 수 없습니다.")
		PaymentMethodType type,
		@Schema(description = "신용카드 이용 기간 마감일. 말일은 31입니다.", minimum = "1", maximum = "31")
		Integer closingDay,
		@Schema(description = "신용카드 결제일", minimum = "1", maximum = "31")
		Integer paymentDay,
		@Schema(description = "마감 월과 결제 월의 차이. 0이면 결제일이 마감일보다 늦어야 합니다.", minimum = "0", maximum = "2")
		Integer paymentMonthOffset,
		@Schema(description = "신용·체크카드 월 실적 목표 금액(원)", minimum = "0")
		Long performanceTarget,
		@Schema(description = "모든 결제수단에 적을 수 있는 혜택 메모")
		String performanceBenefit,
		@Schema(description = "연회비(원). 청구 월과 일을 함께 입력하세요.", minimum = "0")
		Long annualFee,
		@Schema(description = "연회비 청구 월", minimum = "1", maximum = "12")
		Integer annualFeeMonth,
		@Schema(description = "연회비 청구 일", minimum = "1", maximum = "31")
		Integer annualFeeDay) {

	public static final String CREDIT_EXAMPLE = """
			{"name":"예시 신용카드","type":"CREDIT","closingDay":31,"paymentDay":14,"paymentMonthOffset":1,
			 "performanceTarget":200000,"performanceBenefit":"커피 10% 할인","annualFee":15000,"annualFeeMonth":3,"annualFeeDay":10}
			""";

	public PaymentCycle cycle() {
		return PaymentCycle.fromNullable(closingDay, paymentDay, paymentMonthOffset);
	}

	public AnnualFee fee() {
		return AnnualFee.fromNullable(annualFee, annualFeeMonth, annualFeeDay);
	}
}
