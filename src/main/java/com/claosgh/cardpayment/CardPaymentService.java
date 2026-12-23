package com.claosgh.cardpayment;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.claosgh.cardpayment.dto.CardPaymentResponse;
import com.claosgh.cardpayment.dto.MonthlyCardPaymentsResponse;
import com.claosgh.cardpayment.dto.MonthlyCardPaymentsResponse.PaymentItem;
import com.claosgh.expense.Expense;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CardPaymentService {

	private final CardPaymentRepository payments;

	public void createFor(Expense expense) {
		if (!expense.hasCardPayments()) {
			return;
		}
		var cycle = expense.getPaymentMethod().getPaymentCycle();
		var plan = new InstallmentPlan(expense.getAmount(), expense.getInstallmentMonths());
		for (int no = 1; no <= plan.months(); no++) {
			var dueDate = PaymentDueDateCalculator.calculate(expense.getUsedDate(), cycle, no);
			payments.save(new CardPayment(expense, no, plan.amountFor(no), dueDate));
		}
	}

	public void rebuildFor(Expense expense) {
		// 같은 회차 번호로 다시 등록하기 전에 기존 행을 DB에서 먼저 삭제한다.
		payments.deleteForExpense(expense.getUser().getId(), expense.getId());
		createFor(expense);
	}

	@Transactional(readOnly = true)
	public Map<Long, List<CardPaymentResponse>> forExpenses(long userId, List<Long> expenseIds) {
		return payments.findForExpenses(userId, expenseIds).stream().collect(Collectors.groupingBy(
				payment -> payment.getExpense().getId(), Collectors.mapping(CardPaymentResponse::from, Collectors.toList())));
	}

	@Transactional(readOnly = true)
	public MonthlyCardPaymentsResponse monthly(long userId, YearMonth month, Long paymentMethodId) {
		var rows = payments.findMonthly(userId, month.atDay(1), month.atEndOfMonth(), paymentMethodId);
		long total = rows.isEmpty() ? 0 : rows.getFirst().getTotalAmount();
		var items = rows.stream().map(row -> PaymentItem.from(row.getPayment())).toList();
		return new MonthlyCardPaymentsResponse(month.toString(), total, items);
	}

	public CardPaymentResponse changeAmount(long userId, long id, long amount) {
		var payment = payments.findForUpdateByIdAndExpense_User_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
		payment.changeAmount(amount);
		return CardPaymentResponse.from(payment);
	}
}
