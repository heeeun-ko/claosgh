package com.claosgh.category;

import java.util.List;
import com.claosgh.category.dto.CategoryRequest;
import com.claosgh.category.dto.CategoryResponse;
import com.claosgh.global.OrderedSetting;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import com.claosgh.user.User;
import com.claosgh.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.claosgh.global.DomainChecks.requireField;

@Service
@RequiredArgsConstructor
@Transactional
public class CategoryService {

	private static final List<DefaultCategory> EXPENSE_DEFAULTS = List.of(
			new DefaultCategory("식비", "#EF4444"),
			new DefaultCategory("카페", "#92400E"),
			new DefaultCategory("교통", "#3B82F6"),
			new DefaultCategory("쇼핑", "#F59E0B"),
			new DefaultCategory("생활", "#10B981"),
			new DefaultCategory("의료", "#EC4899"),
			new DefaultCategory("문화", "#8B5CF6"),
			new DefaultCategory("경조사", "#0D9488"),
			new DefaultCategory("기타", "#64748B")
	);

	private static final List<DefaultCategory> INCOME_DEFAULTS = List.of(
			new DefaultCategory("월급", "#059669"),
			new DefaultCategory("상여금", "#2563EB"),
			new DefaultCategory("용돈", "#D97706"),
			new DefaultCategory("기타", "#64748B")
	);

	private final CategoryRepository categories;
	private final UserService users;

	@Transactional(readOnly = true)
	public List<CategoryResponse> list(long userId, CategoryType type, boolean includeInactive) {
		return categories.findSettings(userId, type, includeInactive).stream()
				.map(CategoryResponse::from).toList();
	}

	public Category requireForEntry(long userId, long id) {
		return categories.findForEntryByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public void reorder(long userId, CategoryType type, List<Long> ids) {
		users.requireUserForUpdate(userId);
		OrderedSetting.reorder(categories.findAllByUser_IdAndTypeOrderById(userId, type), ids);
	}

	public CategoryResponse create(long userId, CategoryRequest request) {
		// 같은 사용자의 동시 등록도 마지막 순서를 차례로 읽도록 한다.
		User owner = users.requireUserForUpdate(userId);
		String name = request.name().strip();
		requireAvailableName(userId, request.type(), name);
		int order = request.sortOrder() == null ? nextSortOrder(userId, request.type()) : request.sortOrder();
		var category = new Category(owner, request.type(), name, request.color(), order);
		return CategoryResponse.from(categories.save(category));
	}

	private void requireAvailableName(long userId, CategoryType type, String name) {
		if (categories.existsByUser_IdAndTypeAndName(userId, type, name)) {
			throw new BusinessException(ErrorCode.DUPLICATE_NAME);
		}
	}

	private int nextSortOrder(long userId, CategoryType type) {
		int last = categories.maxSortOrder(userId, type);
		requireField(last < Integer.MAX_VALUE, "sortOrder", "마지막 순서가 최댓값입니다. 순서를 지정해 주세요.");
		return last + 1;
	}

	public CategoryResponse update(long userId, long id, CategoryRequest request) {
		var category = forUpdate(userId, id, request.type());
		requireField(request.sortOrder() != null, "sortOrder", "수정할 때는 정렬 순서를 입력해 주세요.");
		String name = request.name().strip();
		if (!category.getName().equals(name)) {
			requireAvailableName(userId, request.type(), name);
		}
		category.revise(name, request.color(), request.sortOrder());
		return CategoryResponse.from(category);
	}

	public CategoryResponse changeActive(long userId, long id, CategoryType type, boolean active) {
		var category = forUpdate(userId, id, type);
		category.changeActive(active);
		return CategoryResponse.from(category);
	}

	public void delete(long userId, long id, CategoryType type) {
		// 내역 저장과 같은 행을 잠가, 확인과 삭제 사이에 새 내역이 연결되지 않게 한다.
		var category = forUpdate(userId, id, type);
		if (categories.isUsed(id)) {
			throw new BusinessException(ErrorCode.CATEGORY_IN_USE);
		}
		categories.delete(category);
	}

	private Category forUpdate(long userId, long id, CategoryType type) {
		return categories.findForUpdateByIdAndUser_IdAndType(id, userId, type)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public void createDefaults(User user) {
		createDefaults(user, CategoryType.EXPENSE, EXPENSE_DEFAULTS);
		createDefaults(user, CategoryType.INCOME, INCOME_DEFAULTS);
	}

	public void createMissingIncomeDefaults() {
		// 숨긴 항목을 포함해 기존 설정이 하나라도 있으면 사용자 설정을 그대로 둔다.
		for (User user : categories.findUsersWithoutCategories(CategoryType.INCOME)) {
			createDefaults(user, CategoryType.INCOME, INCOME_DEFAULTS);
		}
	}

	private void createDefaults(User user, CategoryType type, List<DefaultCategory> defaults) {
		int sortOrder = 1;
		for (DefaultCategory category : defaults) {
			categories.save(new Category(user, type, category.name(), category.color(), sortOrder++));
		}
	}

	private record DefaultCategory(String name, String color) {
	}
}
