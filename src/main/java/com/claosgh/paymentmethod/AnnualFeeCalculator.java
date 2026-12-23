package com.claosgh.paymentmethod;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public final class AnnualFeeCalculator {

	private final Clock clock;

	public AnnualFeeCalculator(Clock clock) {
		this.clock = Objects.requireNonNull(clock);
	}

	public NextCharge nextCharge(AnnualFee fee) {
		var today = LocalDate.now(clock);
		var nextDate = chargeDate(fee, today.getYear());
		if (nextDate.isBefore(today)) {
			nextDate = chargeDate(fee, today.getYear() + 1);
		}
		return new NextCharge(nextDate, ChronoUnit.DAYS.between(today, nextDate));
	}

	public static LocalDate chargeDate(AnnualFee fee, int year) {
		var month = YearMonth.of(year, fee.month());
		return month.atDay(Math.min(fee.day(), month.lengthOfMonth()));
	}

	public record NextCharge(LocalDate nextDate, long daysLeft) {
	}
}
