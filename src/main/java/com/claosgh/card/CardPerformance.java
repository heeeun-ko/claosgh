package com.claosgh.card;

import java.math.BigInteger;

public record CardPerformance(long used, Long target, Long remaining, Boolean achieved, Integer rate, String benefit) {

	public static CardPerformance calculate(long used, Long target, String benefit) {
		if (target == null) {
			return new CardPerformance(used, null, null, null, null, benefit);
		}
		boolean achieved = used >= target;
		int rate = achieved ? 100 : percentage(used, target);
		return new CardPerformance(used, target, Math.max(target - used, 0), achieved, rate, benefit);
	}

	private static int percentage(long used, long target) {
		// 원 단위 금액에 100을 곱할 때 long 범위를 넘더라도 정수로 정확히 계산한다.
		return BigInteger.valueOf(used).multiply(BigInteger.valueOf(100)).divide(BigInteger.valueOf(target)).intValueExact();
	}
}
