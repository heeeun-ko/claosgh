package com.claosgh.paymentmethod;

import java.util.List;

import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import com.claosgh.paymentmethod.dto.PaymentMethodRequest;
import com.claosgh.paymentmethod.dto.PaymentMethodResponse;
import com.claosgh.user.User;
import com.claosgh.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentMethodService {

	private final PaymentMethodRepository paymentMethods;
	private final UserService users;

	@Transactional(readOnly = true)
	public List<PaymentMethodResponse> list(long userId, boolean includeInactive) {
		return paymentMethods.findSettings(userId, includeInactive).stream()
				.map(PaymentMethodResponse::from).toList();
	}

	public PaymentMethod requireForExpense(long userId, long id) {
		return paymentMethods.findForExpenseByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public PaymentMethodResponse create(long userId, PaymentMethodRequest request) {
		var method = new PaymentMethod(users.requireUser(userId), request.name().strip(), request.type(),
				request.cycle(), request.performanceTarget(), request.performanceBenefit(), request.fee());
		return PaymentMethodResponse.from(paymentMethods.save(method));
	}

	public PaymentMethodResponse update(long userId, long id, PaymentMethodRequest request) {
		var method = forUpdate(userId, id);
		method.revise(request.name().strip(), request.type(), request.cycle(),
				request.performanceTarget(), request.performanceBenefit(), request.fee());
		return PaymentMethodResponse.from(method);
	}

	public PaymentMethodResponse changeActive(long userId, long id, boolean active) {
		var method = forUpdate(userId, id);
		method.changeActive(active);
		return PaymentMethodResponse.from(method);
	}

	private PaymentMethod forUpdate(long userId, long id) {
		return paymentMethods.findForUpdateByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public void createDefaults(User user) {
		paymentMethods.save(new PaymentMethod(user, "현금", PaymentMethodType.CASH, null, null, null, null));
		paymentMethods.save(new PaymentMethod(user, "계좌이체", PaymentMethodType.TRANSFER, null, null, null, null));
	}
}
