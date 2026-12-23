package com.claosgh.card;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class CardPerformanceTest {

	@ParameterizedTest(name = "사용액 {0}원, 목표 {1}원 → 잔여 {2}원, 달성률 {4}%", quoteTextArguments = false)
	@CsvSource({
			"0, 0, 0, true, 100",
			"1, 0, 0, true, 100",
			"0, 200000, 200000, false, 0",
			"40000, 120000, 80000, false, 33",
			"199999, 200000, 1, false, 99",
			"200000, 200000, 0, true, 100",
			"200001, 200000, 0, true, 100",
			"9223372036854775806, 9223372036854775807, 1, false, 99"
	})
	void calculatesRemainingAndTruncatesPercentage(long used, long target, long remaining, boolean achieved, int rate) {
		var performance = CardPerformance.calculate(used, target, "할인");
		assertThat(performance).isEqualTo(new CardPerformance(used, target, remaining, achieved, rate, "할인"));
	}

	@Test
	void keepsBenefitWhenThereIsNoTarget() {
		var performance = CardPerformance.calculate(40_000, null, "적립");
		assertThat(performance).isEqualTo(new CardPerformance(40_000, null, null, null, null, "적립"));
	}
}
