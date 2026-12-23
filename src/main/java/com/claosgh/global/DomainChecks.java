package com.claosgh.global;

import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;

public final class DomainChecks {

	private DomainChecks() {
	}

	public static void require(boolean condition) {
		if (!condition) {
			throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION);
		}
	}

	public static String requiredText(String value) {
		require(value != null && !value.isBlank());
		return value;
	}
}
