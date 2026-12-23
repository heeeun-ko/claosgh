package com.claosgh.paymentmethod;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import static com.claosgh.global.DomainChecks.require;

@Embeddable
public record PaymentCycle(
		@Column(name = "closing_day") int closingDay,
		@Column(name = "payment_day") int paymentDay,
		@Column(name = "payment_month_offset") int paymentMonthOffset) {

	public PaymentCycle {
		require(closingDay >= 1 && closingDay <= 31);
		require(paymentDay >= 1 && paymentDay <= 31);
		require(paymentMonthOffset >= 0 && paymentMonthOffset <= 2);
		require(paymentMonthOffset != 0 || paymentDay > closingDay);
	}
}
