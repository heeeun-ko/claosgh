package com.claosgh.paymentmethod;

public enum PaymentMethodType {
	CREDIT, DEBIT, TRANSFER, CASH;

	public boolean isCard() {
		return this == CREDIT || this == DEBIT;
	}
}
