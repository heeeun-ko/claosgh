package com.claosgh.paymentmethod;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import static com.claosgh.global.DomainChecks.requireField;

@Embeddable
public record PaymentCycle(
		@Column(name = "closing_day") int closingDay,
		@Column(name = "payment_day") int paymentDay,
		@Column(name = "payment_month_offset") int paymentMonthOffset) {

	public PaymentCycle {
		requireField(closingDay >= 1 && closingDay <= 31, "closingDay", "마감일은 1~31일로 입력해 주세요.");
		requireField(paymentDay >= 1 && paymentDay <= 31, "paymentDay", "결제일은 1~31일로 입력해 주세요.");
		requireField(paymentMonthOffset >= 0 && paymentMonthOffset <= 2,
				"paymentMonthOffset", "결제월 차이는 0~2로 입력해 주세요.");
		requireField(paymentMonthOffset != 0 || paymentDay > closingDay,
				"paymentDay", "같은 달에 결제하는 경우 결제일이 마감일보다 늦어야 합니다.");
	}

	public static PaymentCycle fromNullable(Integer closingDay, Integer paymentDay, Integer paymentMonthOffset) {
		if (closingDay == null && paymentDay == null && paymentMonthOffset == null) {
			return null;
		}
		requireField(closingDay != null, "closingDay", "마감일을 입력해 주세요.");
		requireField(paymentDay != null, "paymentDay", "결제일을 입력해 주세요.");
		requireField(paymentMonthOffset != null, "paymentMonthOffset", "결제월 차이를 입력해 주세요.");
		return new PaymentCycle(closingDay, paymentDay, paymentMonthOffset);
	}
}
