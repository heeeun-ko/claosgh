package com.claosgh.paymentmethod;

import com.claosgh.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentMethodService {

	private final PaymentMethodRepository paymentMethods;

	@Transactional
	public void createDefaults(User user) {
		paymentMethods.save(new PaymentMethod(user, "현금", PaymentMethodType.CASH, null, null, null, null));
		paymentMethods.save(new PaymentMethod(user, "계좌이체", PaymentMethodType.TRANSFER, null, null, null, null));
	}
}
