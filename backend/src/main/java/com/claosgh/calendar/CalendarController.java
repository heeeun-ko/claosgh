package com.claosgh.calendar;

import java.time.YearMonth;
import com.claosgh.calendar.dto.CalendarResponse;
import com.claosgh.global.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "캘린더")
@RestController
@RequestMapping("/api/calendar")
@RequiredArgsConstructor
public class CalendarController {

	private final CalendarService calendar;

	@Operation(summary = "월별 캘린더 조회", description = """
			사용일 기준으로 내 몫을 합산합니다. 실적 제외 지출도 포함합니다.
			카드값은 카드와 결제일별로 합산하고 연회비는 사용 중인 카드만 표시합니다. 둘 다 지출 합계에서는 제외합니다.
			수입은 입금일 기준으로 월 합계(totalIncome)와 입금이 있는 날짜별 금액·건수(incomeDays)를 따로 표시합니다.
			날짜별 상세 내역은 수입 또는 지출 목록에서 from과 to에 같은 날짜를 입력해 확인하세요.
			""")
	@GetMapping
	CalendarResponse monthly(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "조회 월 (YYYY-MM)", example = "2026-12", schema = @Schema(type = "string"))
			@RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month) {
		return calendar.monthly(user.getUserId(), month);
	}
}
