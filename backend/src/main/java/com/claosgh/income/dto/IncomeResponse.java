package com.claosgh.income.dto;

import java.time.LocalDate;
import com.claosgh.income.Income;
import com.claosgh.paymentmethod.PaymentMethodType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":1,"title":"12월 급여","amount":3000000,"receivedDate":"2026-12-25",
		 "category":{"id":10,"name":"월급","color":"#059669"},
		 "paymentMethod":{"id":2,"name":"계좌이체","type":"TRANSFER"},"memo":"세후 입금액"}
		""")
public record IncomeResponse(long id, String title, long amount, LocalDate receivedDate,
		CategoryInfo category, PaymentMethodInfo paymentMethod, String memo) {

	public static IncomeResponse from(Income income) {
		var category = income.getCategory();
		var method = income.getPaymentMethod();
		return new IncomeResponse(income.getId(), income.getTitle(), income.getAmount(), income.getReceivedDate(),
				new CategoryInfo(category.getId(), category.getName(), category.getColor()),
				method == null ? null : new PaymentMethodInfo(method.getId(), method.getName(), method.getType()),
				income.getMemo());
	}

	public record CategoryInfo(long id, String name, String color) {
	}

	public record PaymentMethodInfo(long id, String name, PaymentMethodType type) {
	}
}
