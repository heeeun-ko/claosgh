package com.claosgh.card.dto;

import java.time.LocalDate;
import java.util.List;

import com.claosgh.card.CardPerformance;
import com.claosgh.paymentmethod.PaymentMethodType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"month":"2026-12","totalDueThisMonth":240000,"totalDueNextMonth":400000,
		 "cards":[{"paymentMethodId":3,"name":"예시 신용카드","type":"CREDIT",
		  "performance":{"used":1200000,"target":200000,"remaining":0,"achieved":true,"rate":100,"benefit":"커피 10% 할인"},
		  "dueThisMonth":{"amount":240000,"dueDate":"2026-12-14"},
		  "dueNextMonth":{"amount":400000,"dueDate":"2027-01-14"},
		  "annualFee":{"amount":15000,"nextDate":"2027-03-10","daysLeft":77}}]}
		""")
public record CardSummaryResponse(String month, long totalDueThisMonth, long totalDueNextMonth, List<CardItem> cards) {

	public record CardItem(long paymentMethodId, String name, PaymentMethodType type, CardPerformance performance,
			MonthlyDue dueThisMonth, MonthlyDue dueNextMonth, UpcomingFee annualFee) {
	}

	public record MonthlyDue(long amount, LocalDate dueDate) {
	}

	public record UpcomingFee(long amount, LocalDate nextDate, long daysLeft) {
	}
}
