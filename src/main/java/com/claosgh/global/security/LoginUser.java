package com.claosgh.global.security;

import java.io.Serial;
import java.util.List;

import com.claosgh.user.User;
import lombok.Getter;

@Getter
public final class LoginUser extends org.springframework.security.core.userdetails.User {

	@Serial
	private static final long serialVersionUID = 1L;

	private final long userId;

	LoginUser(User user) {
		super(user.getEmail(), user.getPasswordHash(), List.of());
		this.userId = user.getId();
	}
}
