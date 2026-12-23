package com.claosgh.cardpayment.dto;

import java.time.LocalDate;
import java.util.List;

import com.claosgh.cardpayment.CardPayment;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"month":"2027-01","totalAmount":405000,"payments":[
		 {"id":501,"installmentNo":1,"installmentMonths":3,"amount":405000,"dueDate":"2027-01-14",
		  "expenseId":101,"title":"노트북","usedDate":"2026-12-20","paymentMethodId":3,"paymentMethodName":"예시 신용카드"}]}
		""")
public record MonthlyCardPaymentsResponse(String month, long totalAmount, List<PaymentItem> payments) {

	public record PaymentItem(long id, int installmentNo, int installmentMonths, long amount, LocalDate dueDate,
			long expenseId, String title, LocalDate usedDate, long paymentMethodId, String paymentMethodName) {

		public static PaymentItem from(CardPayment payment) {
			var expense = payment.getExpense();
			var method = expense.getPaymentMethod();
			return new PaymentItem(payment.getId(), payment.getInstallmentNo(), expense.getInstallmentMonths(),
					payment.getAmount(), payment.getDueDate(), expense.getId(), expense.getTitle(),
					expense.getUsedDate(), method.getId(), method.getName());
		}
	}
}
