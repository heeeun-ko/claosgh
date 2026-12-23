package com.claosgh.paymentmethod;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import static com.claosgh.global.DomainChecks.requireField;

@Embeddable
public record AnnualFee(
		@Column(name = "annual_fee") long amount,
		@Column(name = "annual_fee_month") int month,
		@Column(name = "annual_fee_day") int day) {

	public AnnualFee {
		requireField(amount >= 0, "annualFee", "연회비는 0원 이상이어야 합니다.");
		requireField(month >= 1 && month <= 12, "annualFeeMonth", "청구 월은 1~12월로 입력해 주세요.");
		requireField(day >= 1 && day <= 31, "annualFeeDay", "청구 일은 1~31일로 입력해 주세요.");
	}

	public static AnnualFee fromNullable(Long amount, Integer month, Integer day) {
		if (amount == null && month == null && day == null) {
			return null;
		}
		requireField(amount != null, "annualFee", "연회비를 입력해 주세요.");
		requireField(month != null, "annualFeeMonth", "연회비 청구 월을 입력해 주세요.");
		requireField(day != null, "annualFeeDay", "연회비 청구 일을 입력해 주세요.");
		return new AnnualFee(amount, month, day);
	}
}
