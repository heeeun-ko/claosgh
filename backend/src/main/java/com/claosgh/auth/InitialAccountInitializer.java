package com.claosgh.auth;

import java.util.List;

import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.category.CategoryService;
import com.claosgh.paymentmethod.PaymentMethodService;
import com.claosgh.user.User;
import com.claosgh.user.UserService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class InitialAccountInitializer implements ApplicationRunner {

	private static final String EMAIL = "INITIAL_USER_EMAIL";
	private static final String PASSWORD = "INITIAL_USER_PASSWORD";
	private static final String NAME = "INITIAL_USER_NAME";

	private final Environment environment;
	private final Validator validator;
	private final PasswordEncoder passwordEncoder;
	private final UserService users;
	private final CategoryService categories;
	private final PaymentMethodService paymentMethods;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		users.createFirstUser(this::initialUser).ifPresent(user -> {
			categories.createDefaults(user);
			paymentMethods.createDefaults(user);
		});
	}

	private User initialUser() {
		var missing = List.of(EMAIL, PASSWORD, NAME).stream()
				.filter(key -> !StringUtils.hasText(environment.getProperty(key)))
				.toList();
		if (!missing.isEmpty()) {
			throw new IllegalStateException("초기 계정 환경 변수가 필요합니다. " + String.join(", ", missing));
		}

		String email = environment.getRequiredProperty(EMAIL).strip();
		if (!validator.validateValue(LoginRequest.class, "email", email).isEmpty()) {
			throw new IllegalStateException("INITIAL_USER_EMAIL의 이메일 형식을 확인해 주세요.");
		}
		String passwordHash = passwordEncoder.encode(environment.getRequiredProperty(PASSWORD));
		return new User(email, passwordHash, environment.getRequiredProperty(NAME).strip(), null);
	}
}
