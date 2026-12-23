package com.claosgh.expense;

import java.time.LocalDate;
import java.util.List;

import com.claosgh.expense.dto.ExpenseRequest;
import com.claosgh.expense.dto.ExpenseResponse;
import com.claosgh.global.security.LoginUser;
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

@Tag(name = "지출")
@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
public class ExpenseController {

	private final ExpenseService expenses;

	@Operation(summary = "지출 등록", description = """
			카테고리와 결제수단 목록에서 확인한 ID로 예시를 바꾸세요. 신용카드는 일시불도 회차가 생성됩니다.
			결제수단을 생략하면 일시불만 가능합니다. myAmount는 서버가 결제 금액으로 정합니다.
			""")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	ExpenseResponse create(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody ExpenseRequest request) {
		return expenses.create(user.getUserId(), request);
	}

	@Operation(summary = "지출 목록 조회", description = """
			시작일과 종료일을 모두 포함하고 시작일의 1년 뒤 전날까지 조회할 수 있습니다.
			사용일과 ID 내림차순으로 정렬하며 함께 쓴 사람과 결제 회차를 포함합니다.
			""")
	@GetMapping
	List<ExpenseResponse> list(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "사용 시작일", example = "2026-12-01")
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@Parameter(description = "사용 종료일", example = "2026-12-31")
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@Parameter(description = "카테고리 ID") @RequestParam(required = false) Long categoryId,
			@Parameter(description = "결제수단 ID") @RequestParam(required = false) Long paymentMethodId) {
		return expenses.list(user.getUserId(), from, to, categoryId, paymentMethodId);
	}

	@Operation(summary = "지출 상세 조회", description = "수정한 회차 금액과 저장된 결제 예정일을 회차 번호 순으로 확인합니다.")
	@GetMapping("/{id}")
	ExpenseResponse detail(@AuthenticationPrincipal LoginUser user, @PathVariable long id) {
		return expenses.detail(user.getUserId(), id);
	}

	@Operation(summary = "지출 전체 수정", description = """
			등록과 같은 형식으로 모든 값을 보내세요. 생략한 선택 항목은 초기화됩니다.
			금액, 사용일, 결제수단, 할부 개월이 바뀌면 회차를 다시 만들고 직접 수정한 회차 금액도 초기화합니다.
			""")
	@PutMapping("/{id}")
	ExpenseResponse update(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody ExpenseRequest request) {
		return expenses.update(user.getUserId(), id, request);
	}

	@Operation(summary = "지출 삭제", description = "해당 지출의 결제 회차와 함께 쓴 사람 연결을 같이 삭제합니다.")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@AuthenticationPrincipal LoginUser user, @PathVariable long id) {
		expenses.delete(user.getUserId(), id);
	}
}
