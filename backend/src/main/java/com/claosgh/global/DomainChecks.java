package com.claosgh.global;

import java.time.LocalDate;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import com.claosgh.global.error.InvalidFieldException;

public final class DomainChecks {

	private DomainChecks() {
	}

	public static void require(boolean condition) {
		if (!condition) {
			throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION);
		}
	}

	public static void requireField(boolean condition, String field, String message) {
		if (!condition) {
			throw new InvalidFieldException(field, message);
		}
	}

	public static String requiredText(String value) {
		require(value != null && !value.isBlank());
		return value;
	}

	public static void requireWithinYear(LocalDate from, LocalDate to) {
		requireField(!from.isAfter(to), "to", "종료일은 시작일과 같거나 이후여야 합니다.");
		requireField(to.isBefore(from.plusYears(1)), "to", "시작일의 1년 뒤 전날까지만 조회할 수 있습니다.");
	}
}
