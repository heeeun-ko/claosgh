package com.claosgh.cardpayment;

import java.time.LocalDate;

import com.claosgh.global.error.InvalidFieldException;
import com.claosgh.paymentmethod.PaymentCycle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentDueDateCalculatorTest {

	@Test
	@DisplayName("2026-12-20 사용, 3개월 할부 → 2027-01-14, 02-14, 03-14")
	void schedulesInstallmentsAcrossYears() {
		var cycle = new PaymentCycle(31, 14, 1);
		var usedDate = LocalDate.of(2026, 12, 20);

		assertThat(PaymentDueDateCalculator.calculate(usedDate, cycle, 1)).isEqualTo("2027-01-14");
		assertThat(PaymentDueDateCalculator.calculate(usedDate, cycle, 2)).isEqualTo("2027-02-14");
		assertThat(PaymentDueDateCalculator.calculate(usedDate, cycle, 3)).isEqualTo("2027-03-14");
	}

	@ParameterizedTest(name = "마감 {0}일, 결제 {1}일, 차이 {2}개월, {3} 사용 → 첫 결제일 {4}", quoteTextArguments = false)
	@CsvSource({
			" 8, 22, 0, 2026-12-08, 2026-12-22",
			" 8, 22, 0, 2026-12-09, 2027-01-22",
			"31, 14, 1, 2027-02-28, 2027-03-14",
			"30, 14, 1, 2027-01-31, 2027-03-14",
			"15, 31, 0, 2027-02-10, 2027-02-28",
			"15, 31, 0, 2028-02-10, 2028-02-29",
			"31, 14, 1, 2028-02-29, 2028-03-14",
			"30, 31, 0, 2027-04-30, 2027-04-30",
			" 8, 22, 2, 2026-11-09, 2027-02-22"
	})
	void calculatesFirstDueDate(int closingDay, int paymentDay, int offset, LocalDate usedDate, LocalDate expected) {
		var cycle = new PaymentCycle(closingDay, paymentDay, offset);

		assertThat(PaymentDueDateCalculator.calculate(usedDate, cycle, 1)).isEqualTo(expected);
	}

	@Test
	@DisplayName("31일 결제 카드의 2월 결제일은 28일, 3월 결제일은 다시 31일")
	void restoresPaymentDayAfterFebruary() {
		var cycle = new PaymentCycle(15, 31, 0);
		var usedDate = LocalDate.of(2027, 2, 10);

		assertThat(PaymentDueDateCalculator.calculate(usedDate, cycle, 1)).isEqualTo("2027-02-28");
		assertThat(PaymentDueDateCalculator.calculate(usedDate, cycle, 2)).isEqualTo("2027-03-31");
	}

	@Test
	@DisplayName("2026-12-20 사용, 36회차 → 2029-12-14")
	void calculatesLastAllowedInstallment() {
		var cycle = new PaymentCycle(31, 14, 1);

		assertThat(PaymentDueDateCalculator.calculate(LocalDate.of(2026, 12, 20), cycle, 36))
				.isEqualTo("2029-12-14");
	}

	@ParameterizedTest(name = "{0}회차는 허용 범위 밖이므로 거절")
	@ValueSource(ints = {0, 37})
	void rejectsInvalidInstallmentNo(int number) {
		var cycle = new PaymentCycle(31, 14, 1);

		assertThatThrownBy(() -> PaymentDueDateCalculator.calculate(LocalDate.of(2026, 12, 20), cycle, number))
				.isInstanceOf(InvalidFieldException.class)
				.extracting("field").isEqualTo("installmentNo");
	}
}
