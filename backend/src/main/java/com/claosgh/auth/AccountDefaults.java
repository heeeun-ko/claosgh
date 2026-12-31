package com.claosgh.auth;

import com.claosgh.category.CategoryService;
import com.claosgh.paymentmethod.PaymentMethodService;
import com.claosgh.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AccountDefaults {

	private final CategoryService categories;
	private final PaymentMethodService paymentMethods;

	void createFor(User user) {
		categories.createDefaults(user);
		paymentMethods.createDefaults(user);
	}

	void updateExistingAccounts() {
		categories.createMissingIncomeDefaults();
	}
}
