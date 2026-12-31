package com.claosgh.calendar;

import java.time.MonthDay;
import java.time.YearMonth;
import com.claosgh.calendar.dto.CalendarResponse;
import com.claosgh.calendar.dto.CalendarResponse.DailyIncome;
import com.claosgh.calendar.dto.CalendarResponse.DailySpending;
import com.claosgh.calendar.dto.CalendarResponse.ScheduledAmount;
import com.claosgh.paymentmethod.AnnualFeeCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class CalendarService {

	private final CalendarRepository calendar;

	public CalendarResponse monthly(long userId, YearMonth month) {
		var start = month.atDay(1);
		var end = month.atEndOfMonth();
		var rows = calendar.spending(userId, start, end);
		long total = rows.isEmpty() ? 0 : rows.getFirst().getTotalSpent();
		var days = rows.stream()
				.map(row -> new DailySpending(row.getSpentOn(), row.getSpent(), row.getExpenseCount()))
				.toList();
		var incomeRows = calendar.income(userId, start, end);
		long totalIncome = incomeRows.isEmpty() ? 0 : incomeRows.getFirst().getTotalIncome();
		var incomeDays = incomeRows.stream()
				.map(row -> new DailyIncome(row.getReceivedOn(), row.getAmount(), row.getIncomeCount()))
				.toList();
		var payments = calendar.payments(userId, start, end).stream()
				.map(row -> new ScheduledAmount(row.getPaymentMethodId(), row.getName(), row.getDueDate(), row.getAmount()))
				.toList();
		var fees = calendar.annualFees(userId, month.getMonthValue()).stream()
				.map(card -> new ScheduledAmount(card.getId(), card.getName(),
						AnnualFeeCalculator.chargeDate(card.getAnnualFee(), month.getYear()), card.getAnnualFee().amount()))
				.toList();
		var birthday = calendar.birthday(userId)
				.filter(date -> date.getMonth() == month.getMonth())
				.map(date -> MonthDay.from(date).atYear(month.getYear()))
				.orElse(null);
		return new CalendarResponse(month.toString(), total, days, totalIncome, incomeDays, payments, fees, birthday);
	}
}
