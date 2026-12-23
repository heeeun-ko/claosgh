package com.claosgh.cardpayment;

import java.time.LocalDate;
import java.time.YearMonth;

import com.claosgh.paymentmethod.PaymentCycle;

import static com.claosgh.global.DomainChecks.requireField;

public final class PaymentDueDateCalculator {

	private PaymentDueDateCalculator() {
	}

	public static LocalDate calculate(LocalDate usedDate, PaymentCycle cycle, int installmentNo) {
		requireField(installmentNo >= 1 && installmentNo <= InstallmentPlan.MAX_MONTHS,
				"installmentNo", "회차 번호는 1~36으로 입력해 주세요.");

		var usedMonth = YearMonth.from(usedDate);
		var closingDate = dayInMonth(usedMonth, cycle.closingDay());
		var closingMonth = usedDate.isAfter(closingDate) ? usedMonth.plusMonths(1) : usedMonth;

		// 2월 말일로 조정된 결제일이 다음 회차까지 이어지지 않도록 결제 월부터 구한다.
		var paymentMonth = closingMonth.plusMonths(cycle.paymentMonthOffset() + installmentNo - 1);
		return dayInMonth(paymentMonth, cycle.paymentDay());
	}

	private static LocalDate dayInMonth(YearMonth month, int day) {
		return month.atDay(Math.min(day, month.lengthOfMonth()));
	}
}
