package com.claosgh.person;

import java.util.List;

import com.claosgh.global.dto.ActiveRequest;
import com.claosgh.global.dto.OrderRequest;
import com.claosgh.global.security.LoginUser;
import com.claosgh.person.dto.PersonRequest;
import com.claosgh.person.dto.PersonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

@Tag(name = "사람")
@RestController
@RequestMapping("/api/persons")
@RequiredArgsConstructor
public class PersonController {

	private final PersonService persons;

	@Operation(summary = "사람 목록 조회", description = "함께 지출한 사람을 정렬 순서와 ID 순으로 조회합니다.")
	@GetMapping
	List<PersonResponse> list(@AuthenticationPrincipal LoginUser user,
			@Parameter(description = "true이면 숨긴 항목까지 표시합니다.")
			@RequestParam(defaultValue = "false") boolean includeInactive) {
		return persons.list(user.getUserId(), includeInactive);
	}

	@Operation(summary = "사람 순서 변경", description = "사용 중인 사람 전체의 순서를 저장합니다. 숨긴 항목은 기존 위치를 유지합니다.")
	@PatchMapping("/order")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reorder(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody OrderRequest request) {
		persons.reorder(user.getUserId(), request.ids());
	}

	@Operation(summary = "사람 등록", description = "함께 지출한 사람의 이름을 등록합니다. 동명이인도 등록할 수 있습니다.")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	PersonResponse create(@AuthenticationPrincipal LoginUser user, @Valid @RequestBody PersonRequest request) {
		return persons.create(user.getUserId(), request);
	}

	@Operation(summary = "사람 수정", description = "이름을 변경합니다. 지난 지출과의 연결은 유지됩니다.")
	@PutMapping("/{id}")
	PersonResponse update(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody PersonRequest request) {
		return persons.update(user.getUserId(), id, request);
	}

	@Operation(summary = "사람 숨기기·복구", description = "active를 false로 지정하면 기본 목록에서 숨기고, true로 지정하면 다시 표시합니다.")
	@PatchMapping("/{id}/active")
	PersonResponse changeActive(@AuthenticationPrincipal LoginUser user, @PathVariable long id,
			@Valid @RequestBody ActiveRequest request) {
		return persons.changeActive(user.getUserId(), id, request.active());
	}

	@Operation(summary = "사람 삭제", description = "지출 내역에 연결된 사람은 삭제할 수 없습니다. 숨기기를 사용하세요.")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@AuthenticationPrincipal LoginUser user, @PathVariable long id) {
		persons.delete(user.getUserId(), id);
	}
}
