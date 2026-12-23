package com.claosgh.cardpayment;

import java.util.stream.IntStream;

import com.claosgh.global.error.InvalidFieldException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InstallmentPlanTest {

	@ParameterizedTest(name = "{0}원 3개월 → {1}원, {2}원, {3}원", quoteTextArguments = false)
	@CsvSource({
			"1200000, 400000, 400000, 400000",
			" 100000,  33334,  33333,  33333",
			" 100001,  33335,  33333,  33333"
	})
	void addsEntireRemainderToFirstInstallment(long amount, long first, long second, long third) {
		var plan = new InstallmentPlan(amount, 3);

		assertThat(plan.amountFor(1)).isEqualTo(first);
		assertThat(plan.amountFor(2)).isEqualTo(second);
		assertThat(plan.amountFor(3)).isEqualTo(third);
	}

	@Test
	@DisplayName("일시불은 첫 회차에 전액 반영")
	void returnsEntireAmountForSinglePayment() {
		assertThat(new InstallmentPlan(3_000_000_000L, 1).amountFor(1)).isEqualTo(3_000_000_000L);
	}

	@ParameterizedTest(name = "{0}원 36개월 할부의 모든 회차는 1원 이상이고 합계는 원금과 동일")
	@ValueSource(longs = {36, Long.MAX_VALUE})
	void preservesAmountAtBoundaries(long amount) {
		var plan = new InstallmentPlan(amount, 36);

		var amounts = IntStream.rangeClosed(1, plan.months()).mapToLong(plan::amountFor).summaryStatistics();

		assertThat(amounts.getMin()).isPositive();
		assertThat(amounts.getSum()).isEqualTo(amount);
	}

	@ParameterizedTest(name = "{0}원, {1}개월 → {2} 오류", quoteTextArguments = false)
	@CsvSource({
			"100,  0, installmentMonths",
			"100, 37, installmentMonths",
			"  0,  1, amount",
			"  2,  3, amount"
	})
	void rejectsInvalidPlan(long amount, int months, String field) {
		assertThatThrownBy(() -> new InstallmentPlan(amount, months))
				.isInstanceOf(InvalidFieldException.class)
				.extracting("field").isEqualTo(field);
	}

	@ParameterizedTest(name = "3개월 할부에서 {0}회차는 거절")
	@ValueSource(ints = {0, 4})
	void rejectsNumberOutsideThePlan(int number) {
		var plan = new InstallmentPlan(100_000, 3);

		assertThatThrownBy(() -> plan.amountFor(number))
				.isInstanceOf(InvalidFieldException.class)
				.extracting("field").isEqualTo("installmentNo");
	}
}
