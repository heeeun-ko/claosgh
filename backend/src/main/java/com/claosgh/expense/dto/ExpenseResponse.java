package com.claosgh.expense.dto;

import java.time.LocalDate;
import java.util.List;

import com.claosgh.cardpayment.dto.CardPaymentResponse;
import com.claosgh.expense.Expense;
import com.claosgh.paymentmethod.PaymentMethodType;
import com.claosgh.person.Person;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":101,"title":"노트북","amount":1200000,"myAmount":1200000,"usedDate":"2026-12-20",
		 "category":{"id":4,"name":"쇼핑","color":"#F59E0B"},
		 "paymentMethod":{"id":3,"name":"예시 신용카드","type":"CREDIT"},
		 "installmentMonths":3,"performanceExcluded":false,"persons":[],"memo":null,
		 "cardPayments":[{"id":501,"installmentNo":1,"amount":400000,"dueDate":"2027-01-14"},
		                 {"id":502,"installmentNo":2,"amount":400000,"dueDate":"2027-02-14"},
		                 {"id":503,"installmentNo":3,"amount":400000,"dueDate":"2027-03-14"}]}
		""")
public record ExpenseResponse(long id, String title, long amount, long myAmount, LocalDate usedDate,
		CategoryInfo category, PaymentMethodInfo paymentMethod, int installmentMonths, boolean performanceExcluded,
		List<PersonInfo> persons, String memo, List<CardPaymentResponse> cardPayments) {

	public static ExpenseResponse from(Expense expense, List<Person> people, List<CardPaymentResponse> payments) {
		var category = expense.getCategory();
		var method = expense.getPaymentMethod();
		return new ExpenseResponse(expense.getId(), expense.getTitle(), expense.getAmount(), expense.getMyAmount(),
				expense.getUsedDate(), new CategoryInfo(category.getId(), category.getName(), category.getColor()),
				method == null ? null : new PaymentMethodInfo(method.getId(), method.getName(), method.getType()),
				expense.getInstallmentMonths(), expense.isPerformanceExcluded(),
				people.stream().map(person -> new PersonInfo(person.getId(), person.getName())).toList(),
				expense.getMemo(), payments);
	}

	public record CategoryInfo(long id, String name, String color) {
	}

	public record PaymentMethodInfo(long id, String name, PaymentMethodType type) {
	}

	public record PersonInfo(long id, String name) {
	}
}
