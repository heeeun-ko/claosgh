package com.claosgh.global;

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
}
