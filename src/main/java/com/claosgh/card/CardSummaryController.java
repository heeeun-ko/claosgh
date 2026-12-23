package com.claosgh.card;

import java.time.YearMonth;

import com.claosgh.card.dto.CardSummaryResponse;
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

@Tag(name = "카드 탭")
@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardSummaryController {

	private final CardSummaryService cards;

	@Operation(summary = "카드별 실적과 결제 예정 금액 조회", description = """
			할부도 사용한 달에 전액 반영하며 실적 제외 지출은 뺍니다. 목표가 0원이면 달성률은 100%입니다.
			목표가 없으면 사용액과 혜택 메모를 표시하고 목표, 남은 금액, 달성 여부, 달성률은 null입니다.

			카드값은 조회 월과 다음 달의 결제 예정일 기준입니다. 숨긴 카드도 두 달 안에 낼 금액이 있으면 표시합니다.
			한 달에 결제일이 여러 개면 합계와 가장 빠른 결제일을 표시합니다.
			연회비의 다음 청구일과 남은 일수는 서울 시간으로 오늘을 기준으로 계산합니다.
			""")
	@GetMapping("/summary")
	CardSummaryResponse summary(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "조회 월 (YYYY-MM)", example = "2026-12", schema = @Schema(type = "string"))
			@RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month) {
		return cards.summary(user.getUserId(), month);
	}
}
