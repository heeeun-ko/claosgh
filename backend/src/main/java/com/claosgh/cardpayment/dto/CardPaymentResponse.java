package com.claosgh.cardpayment.dto;

import java.time.LocalDate;

import com.claosgh.cardpayment.CardPayment;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":501,"installmentNo":1,"amount":400000,"dueDate":"2027-01-14"}
		""")
public record CardPaymentResponse(long id, int installmentNo, long amount, LocalDate dueDate) {

	public static CardPaymentResponse from(CardPayment payment) {
		return new CardPaymentResponse(payment.getId(), payment.getInstallmentNo(),
				payment.getAmount(), payment.getDueDate());
	}
}
