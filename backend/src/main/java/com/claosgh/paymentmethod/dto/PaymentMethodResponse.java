package com.claosgh.paymentmethod.dto;

import com.claosgh.paymentmethod.AnnualFee;
import com.claosgh.paymentmethod.PaymentCycle;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.paymentmethod.PaymentMethodType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":3,"name":"예시 신용카드","type":"CREDIT","closingDay":31,"paymentDay":14,"paymentMonthOffset":1,
		 "performanceTarget":200000,"performanceBenefit":"커피 10% 할인","annualFee":15000,"annualFeeMonth":3,"annualFeeDay":10,"sortOrder":3,"active":true}
		""")
public record PaymentMethodResponse(
		long id,
		String name,
		PaymentMethodType type,
		Integer closingDay,
		Integer paymentDay,
		Integer paymentMonthOffset,
		Long performanceTarget,
		String performanceBenefit,
		Long annualFee,
		Integer annualFeeMonth,
		Integer annualFeeDay,
		int sortOrder,
		boolean active) {

	public static PaymentMethodResponse from(PaymentMethod method) {
		PaymentCycle cycle = method.getPaymentCycle();
		AnnualFee fee = method.getAnnualFee();
		return new PaymentMethodResponse(
				method.getId(), method.getName(), method.getType(),
				cycle == null ? null : cycle.closingDay(),
				cycle == null ? null : cycle.paymentDay(),
				cycle == null ? null : cycle.paymentMonthOffset(),
				method.getPerformanceTarget(), method.getPerformanceBenefit(),
				fee == null ? null : fee.amount(),
				fee == null ? null : fee.month(),
				fee == null ? null : fee.day(),
				method.getSortOrder(), method.isActive());
	}
}
