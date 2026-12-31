package com.claosgh.global.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public enum ErrorCode {
	VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "입력값을 확인해 주세요."),
	BUSINESS_RULE_VIOLATION(HttpStatus.BAD_REQUEST, "요청이 업무 규칙에 맞지 않습니다."),
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),
	LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호를 확인해 주세요."),
	CSRF_INVALID(HttpStatus.FORBIDDEN, "CSRF 토큰을 확인해 주세요."),
	DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 가입한 이메일이에요. 로그인해 주세요."),
	NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 데이터를 찾을 수 없습니다."),
	SETTINGS_CHANGED(HttpStatus.CONFLICT, "현재 사용 중인 항목과 일치하지 않아요. 새 목록에서 다시 이동해 주세요."),
	DUPLICATE_NAME(HttpStatus.CONFLICT, "이미 사용 중인 이름입니다."),
	CATEGORY_IN_USE(HttpStatus.CONFLICT, "수입·지출 내역에 쓰인 카테고리는 삭제할 수 없고 숨기기만 할 수 있어요.");

	private final HttpStatus status;
	private final String detail;

	ErrorCode(HttpStatus status, String detail) {
		this.status = status;
		this.detail = detail;
	}

	public ProblemDetail problem() {
		var problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setProperty("code", name());
		return problem;
	}
}
