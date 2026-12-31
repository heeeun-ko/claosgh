package com.claosgh.calendar.dto;

import java.time.LocalDate;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"month":"2026-12","totalSpent":1205500,
		 "days":[{"date":"2026-12-20","spent":1200000,"count":1},{"date":"2026-12-21","spent":5500,"count":1}],
		 "totalIncome":3000000,"incomeDays":[{"date":"2026-12-25","amount":3000000,"count":1}],
		 "cardPayments":[{"paymentMethodId":3,"name":"예시 신용카드","dueDate":"2026-12-14","amount":240000}],
		 "annualFees":[{"paymentMethodId":4,"name":"예시 체크카드","dueDate":"2026-12-10","amount":10000}],
		 "birthday":null}
		""")
public record CalendarResponse(String month, long totalSpent, List<DailySpending> days,
		long totalIncome, List<DailyIncome> incomeDays,
		List<ScheduledAmount> cardPayments, List<ScheduledAmount> annualFees, LocalDate birthday) {

	public record DailySpending(LocalDate date, long spent, long count) {
	}

	public record DailyIncome(LocalDate date, long amount, long count) {
	}

	public record ScheduledAmount(long paymentMethodId, String name, LocalDate dueDate, long amount) {
	}
}
