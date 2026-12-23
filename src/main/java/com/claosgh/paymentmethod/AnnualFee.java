package com.claosgh.paymentmethod;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import static com.claosgh.global.DomainChecks.require;

@Embeddable
public record AnnualFee(
		@Column(name = "annual_fee") long amount,
		@Column(name = "annual_fee_month") int month,
		@Column(name = "annual_fee_day") int day) {

	public AnnualFee {
		require(amount >= 0);
		require(month >= 1 && month <= 12);
		require(day >= 1 && day <= 31);
	}
}
