package com.claosgh.auth;

import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.auth.dto.SignupRequest;
import com.claosgh.auth.dto.UserResponse;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import com.claosgh.user.User;
import com.claosgh.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository contexts;
	private final CsrfTokenRepository csrfTokens;
	private final UserService users;
	private final AccountDefaults defaults;
	private final PasswordEncoder passwordEncoder;
	private final ChangeSessionIdAuthenticationStrategy sessionStrategy = new ChangeSessionIdAuthenticationStrategy();

	@Transactional
	public UserResponse signup(SignupRequest signup) {
		String hash = passwordEncoder.encode(signup.password());
		var user = users.register(new User(signup.email(), hash, signup.name(), signup.birthday()));
		defaults.createFor(user);
		return UserResponse.from(user);
	}

	public void login(LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(login.email(), login.password()));
		} catch (BadCredentialsException ex) {
			throw new BusinessException(ErrorCode.LOGIN_FAILED);
		}

		sessionStrategy.onAuthentication(authentication, request, response);
		var context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		contexts.saveContext(context, request, response);
		csrfTokens.saveToken(csrfTokens.generateToken(request), request, response);
	}

	public UserResponse me(long userId) {
		return users.findById(userId)
				.map(UserResponse::from)
				.orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
	}
}
