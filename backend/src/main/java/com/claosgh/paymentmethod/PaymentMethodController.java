package com.claosgh.paymentmethod;

import java.util.List;

import com.claosgh.global.dto.ActiveRequest;
import com.claosgh.global.dto.OrderRequest;
import com.claosgh.global.security.LoginUser;
import com.claosgh.paymentmethod.dto.PaymentMethodRequest;
import com.claosgh.paymentmethod.dto.PaymentMethodResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "결제수단")
@RestController
@RequestMapping("/api/payment-methods")
@RequiredArgsConstructor
public class PaymentMethodController {

	private final PaymentMethodService paymentMethods;

	@Operation(summary = "결제수단 목록 조회", description = "사용자에게 등록된 결제수단을 정렬 순서와 ID 순으로 조회합니다.")
	@GetMapping
	List<PaymentMethodResponse> list(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "true이면 숨긴 항목까지 표시합니다.")
			@RequestParam(defaultValue = "false") boolean includeInactive) {
		return paymentMethods.list(user.getUserId(), includeInactive);
	}

	@Operation(summary = "결제수단 순서 변경", description = "사용 중인 결제수단 전체의 순서를 저장합니다. 숨긴 항목은 기존 위치를 유지합니다.")
	@PatchMapping("/order")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reorder(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody OrderRequest request) {
		paymentMethods.reorder(user.getUserId(), request.ids());
	}

	@Operation(summary = "결제수단 등록", description = "종류별 예시를 선택하세요. 신용카드는 마감일, 결제일, 결제월 차이가 필수입니다. 실적 목표와 연회비는 신용·체크카드에서만 설정할 수 있습니다.",
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					content = @Content(mediaType = "application/json", schema = @Schema(implementation = PaymentMethodRequest.class),
							examples = {
									@ExampleObject(name = "신용카드", value = PaymentMethodRequest.CREDIT_EXAMPLE),
									@ExampleObject(name = "체크카드", value = """
											{"name":"예시 체크카드","type":"DEBIT","performanceTarget":100000}
											"""),
									@ExampleObject(name = "계좌이체", value = """
											{"name":"생활비 이체","type":"TRANSFER"}
											"""),
									@ExampleObject(name = "현금", value = """
											{"name":"용돈","type":"CASH"}
											""")
							})))
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	PaymentMethodResponse create(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody PaymentMethodRequest request) {
		return paymentMethods.create(user.getUserId(), request);
	}

	@Operation(summary = "결제수단 수정", description = "종류는 생략하거나 기존 값을 입력하세요. 생략한 선택 항목은 비워집니다. 결제 주기를 변경해도 기존 회차의 예정일은 유지됩니다.")
	@PutMapping("/{id}")
	PaymentMethodResponse update(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody PaymentMethodRequest request) {
		return paymentMethods.update(user.getUserId(), id, request);
	}

	@Operation(summary = "결제수단 숨기기·복구", description = "active를 false로 지정하면 기본 목록에서 숨기고, true로 지정하면 다시 표시합니다.")
	@PatchMapping("/{id}/active")
	PaymentMethodResponse changeActive(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody ActiveRequest request) {
		return paymentMethods.changeActive(user.getUserId(), id, request.active());
	}

	@Operation(summary = "결제수단 삭제", description = "수입·지출 내역에 쓰인 결제수단은 삭제할 수 없습니다. 숨기기를 사용하세요.")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@AuthenticationPrincipal LoginUser user, @PathVariable long id) {
		paymentMethods.delete(user.getUserId(), id);
	}
}
