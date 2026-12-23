package com.claosgh.cardpayment;

import static com.claosgh.global.DomainChecks.requireField;

public record InstallmentPlan(long amount, int months) {

	static final int MAX_MONTHS = 36;

	public InstallmentPlan {
		requireField(months >= 1 && months <= MAX_MONTHS, "installmentMonths", "할부 개월은 1~36으로 입력해 주세요.");
		requireField(amount >= months, "amount", "결제 금액은 할부 개월 수 이상이어야 합니다.");
	}

	public long amountFor(int installmentNo) {
		requireField(installmentNo >= 1 && installmentNo <= months, "installmentNo", "할부 기간에 포함된 회차를 입력해 주세요.");
		long base = amount / months;
		return installmentNo == 1 ? base + amount % months : base;
	}
}
