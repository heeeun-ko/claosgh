package com.claosgh.auth;

import com.claosgh.auth.dto.CsrfResponse;
import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.auth.dto.SignupRequest;
import com.claosgh.auth.dto.UserResponse;
import com.claosgh.global.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@Operation(summary = "CSRF 토큰 발급", description = "XSRF-TOKEN 쿠키를 발급합니다. Swagger UI에서는 자동으로 처리합니다.")
	@GetMapping("/csrf")
	CsrfResponse csrf(@Parameter(hidden = true) CsrfToken token) {
		return new CsrfResponse(token.getHeaderName(), token.getToken());
	}

	@Operation(summary = "회원가입", description = "이메일, 비밀번호(8자 이상), 이름으로 가입합니다. 생일은 선택 사항입니다. "
			+ "기본 카테고리와 결제수단이 생성되며 가입 후 별도로 로그인해야 합니다.")
	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	UserResponse signup(@Valid @RequestBody SignupRequest signup) {
		return authService.signup(signup);
	}

	@Operation(summary = "로그인", description = "이메일과 비밀번호를 확인하고 SESSION 쿠키와 새 CSRF 토큰을 발급합니다. 성공 시 응답 본문은 비어 있습니다.")
	@PostMapping("/login")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void login(@Valid @RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
		authService.login(login, request, response);
	}

	@Operation(summary = "내 정보 조회", description = "현재 세션에 로그인한 사용자의 정보를 조회합니다.")
	@GetMapping("/me")
	UserResponse me(@AuthenticationPrincipal LoginUser user) {
		return authService.me(user.getUserId());
	}
}
