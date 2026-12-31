package com.claosgh.paymentmethod;

import java.util.List;
import com.claosgh.global.OrderedSetting;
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

	public PaymentMethod forEntry(long userId, Long id) {
		if (id == null) {
			return null;
		}
		return paymentMethods.findForEntryByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public void reorder(long userId, List<Long> ids) {
		users.requireUserForUpdate(userId);
		OrderedSetting.reorder(paymentMethods.findAllByUser_IdOrderById(userId), ids);
	}

	public PaymentMethodResponse create(long userId, PaymentMethodRequest request) {
		var method = new PaymentMethod(users.requireUserForUpdate(userId), request.name().strip(), request.type(),
				request.cycle(), request.performanceTarget(), request.performanceBenefit(), request.fee());
		method.appendAfter(paymentMethods.maxSortOrder(userId));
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

	public void delete(long userId, long id) {
		// 내역 저장과 같은 행을 잠가, 확인과 삭제 사이에 새 내역이 연결되지 않게 한다.
		var method = forUpdate(userId, id);
		if (paymentMethods.isUsed(id)) {
			throw new BusinessException(ErrorCode.SETTING_IN_USE);
		}
		paymentMethods.delete(method);
	}

	private PaymentMethod forUpdate(long userId, long id) {
		return paymentMethods.findForUpdateByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public void createDefaults(User user) {
		var cash = new PaymentMethod(user, "현금", PaymentMethodType.CASH, null, null, null, null);
		var transfer = new PaymentMethod(user, "계좌이체", PaymentMethodType.TRANSFER, null, null, null, null);
		cash.appendAfter(0);
		transfer.appendAfter(cash.getSortOrder());
		paymentMethods.save(cash);
		paymentMethods.save(transfer);
	}
}
