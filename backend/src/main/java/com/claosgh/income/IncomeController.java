package com.claosgh.income;

import java.time.LocalDate;
import java.util.List;
import com.claosgh.global.security.LoginUser;
import com.claosgh.income.dto.IncomeRequest;
import com.claosgh.income.dto.IncomeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "수입")
@RestController
@RequestMapping("/api/incomes")
@RequiredArgsConstructor
public class IncomeController {

	private final IncomeService incomes;

	@Operation(summary = "수입 등록", description = """
			GET /api/categories?type=INCOME으로 확인한 카테고리 ID를 입력하세요.
			입금 수단은 GET /api/payment-methods에서 현금(CASH) 또는 계좌이체(TRANSFER)의 ID를 선택하거나 생략하세요.
			""")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	IncomeResponse create(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody IncomeRequest request) {
		return incomes.create(user.getUserId(), request);
	}

	@Operation(summary = "수입 목록 조회", description = """
			시작일과 종료일을 모두 포함하고 시작일의 1년 뒤 전날까지 조회할 수 있습니다.
			입금일과 ID 내림차순으로 정렬합니다.
			""")
	@GetMapping
	List<IncomeResponse> list(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "입금 시작일", example = "2026-12-01")
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@Parameter(description = "입금 종료일", example = "2026-12-31")
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@Parameter(description = "수입 카테고리 ID") @RequestParam(required = false) Long categoryId,
			@Parameter(description = "입금 수단 ID") @RequestParam(required = false) Long paymentMethodId) {
		return incomes.list(user.getUserId(), from, to, categoryId, paymentMethodId);
	}

	@Operation(summary = "수입 상세 조회")
	@GetMapping("/{id}")
	IncomeResponse detail(@AuthenticationPrincipal LoginUser user, @PathVariable long id) {
		return incomes.detail(user.getUserId(), id);
	}

	@Operation(summary = "수입 전체 수정", description = "등록과 같은 형식입니다. 입금 수단과 메모를 생략하면 기존 값이 지워집니다.")
	@PutMapping("/{id}")
	IncomeResponse update(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody IncomeRequest request) {
		return incomes.update(user.getUserId(), id, request);
	}

	@Operation(summary = "수입 삭제")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@AuthenticationPrincipal LoginUser user, @PathVariable long id) {
		incomes.delete(user.getUserId(), id);
	}
}
