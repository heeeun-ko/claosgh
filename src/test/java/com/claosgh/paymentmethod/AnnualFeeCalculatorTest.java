package com.claosgh.paymentmethod;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class AnnualFeeCalculatorTest {

	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

	@ParameterizedTest(name = "매년 {0}월 {1}일 청구, 오늘 {2} → 다음 청구일 {3}, {4}일 남음", quoteTextArguments = false)
	@CsvSource({
			" 3, 10, 2026-12-23, 2027-03-10, 77",
			" 3, 10, 2027-03-10, 2027-03-10,  0",
			" 3, 10, 2027-03-09, 2027-03-10,  1",
			" 1,  1, 2026-12-31, 2027-01-01,  1",
			" 2, 29, 2027-02-28, 2027-02-28,  0",
			" 2, 29, 2027-03-01, 2028-02-29, 365",
			" 2, 29, 2028-02-28, 2028-02-29,  1",
			" 2, 29, 2028-03-01, 2029-02-28, 364",
			" 4, 31, 2027-04-01, 2027-04-30, 29"
	})
	void findsNextChargeIncludingToday(int month, int day, LocalDate today, LocalDate expected, long daysLeft) {
		var clock = Clock.fixed(today.atStartOfDay(SEOUL).toInstant(), SEOUL);
		var calculator = new AnnualFeeCalculator(clock);
		var fee = new AnnualFee(15_000, month, day);

		var result = calculator.nextCharge(fee);

		assertThat(result.nextDate()).isEqualTo(expected);
		assertThat(result.daysLeft()).isEqualTo(daysLeft);
	}
}
