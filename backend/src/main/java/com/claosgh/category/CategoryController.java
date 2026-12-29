package com.claosgh.category;

import java.util.List;

import com.claosgh.category.dto.CategoryRequest;
import com.claosgh.category.dto.CategoryResponse;
import com.claosgh.global.dto.ActiveRequest;
import com.claosgh.global.dto.OrderRequest;
import com.claosgh.global.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

@Tag(name = "카테고리")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

	private final CategoryService categories;

	@Operation(summary = "카테고리 목록 조회", description = "지출 카테고리를 정렬 순서와 ID 순으로 조회합니다.")
	@GetMapping
	List<CategoryResponse> list(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "true이면 숨긴 항목까지 표시합니다.")
			@RequestParam(defaultValue = "false") boolean includeInactive) {
		return categories.list(user.getUserId(), includeInactive);
	}

	@Operation(summary = "카테고리 순서 변경", description = "사용 중인 카테고리 전체의 순서를 저장합니다. 숨긴 항목은 기존 위치를 유지합니다.")
	@PatchMapping("/order")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reorder(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody OrderRequest request) {
		categories.reorder(user.getUserId(), request.ids());
	}

	@Operation(summary = "카테고리 등록", description = "이름과 색상을 입력합니다. sortOrder를 생략하면 숨긴 항목을 포함한 마지막 순서 뒤에 추가됩니다.")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CategoryResponse create(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody CategoryRequest request) {
		return categories.create(user.getUserId(), request);
	}

	@Operation(summary = "카테고리 수정", description = "이름, 색상, 정렬 순서를 모두 입력하세요. 숨긴 카테고리와도 이름이 겹칠 수 없습니다.")
	@PutMapping("/{id}")
	CategoryResponse update(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody CategoryRequest request) {
		return categories.update(user.getUserId(), id, request);
	}

	@Operation(summary = "카테고리 숨기기·복구", description = "active를 false로 지정하면 기본 목록에서 숨기고, true로 지정하면 다시 표시합니다.")
	@PatchMapping("/{id}/active")
	CategoryResponse changeActive(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody ActiveRequest request) {
		return categories.changeActive(user.getUserId(), id, request.active());
	}
}
