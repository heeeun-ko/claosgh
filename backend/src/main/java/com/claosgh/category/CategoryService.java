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

	private static final List<DefaultCategory> DEFAULTS = List.of(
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

	private final CategoryRepository categories;
	private final UserService users;

	@Transactional(readOnly = true)
	public List<CategoryResponse> list(long userId, boolean includeInactive) {
		return categories.findSettings(userId, CategoryType.EXPENSE, includeInactive).stream()
				.map(CategoryResponse::from).toList();
	}

	public Category requireForExpense(long userId, long id) {
		return categories.findForExpenseByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public void reorder(long userId, List<Long> ids) {
		users.requireUserForUpdate(userId);
		OrderedSetting.reorder(categories.findAllByUser_IdAndTypeOrderById(userId, CategoryType.EXPENSE), ids);
	}

	public CategoryResponse create(long userId, CategoryRequest request) {
		request.requireExpenseType();
		// 같은 사용자의 동시 등록도 마지막 순서를 차례로 읽도록 한다.
		User owner = users.requireUserForUpdate(userId);
		String name = request.name().strip();
		requireAvailableName(userId, name);
		int order = request.sortOrder() == null ? nextSortOrder(userId) : request.sortOrder();
		var category = new Category(owner, CategoryType.EXPENSE, name, request.color(), order);
		return CategoryResponse.from(categories.save(category));
	}

	private void requireAvailableName(long userId, String name) {
		if (categories.existsByUser_IdAndTypeAndName(userId, CategoryType.EXPENSE, name)) {
			throw new BusinessException(ErrorCode.DUPLICATE_NAME);
		}
	}

	private int nextSortOrder(long userId) {
		int last = categories.maxSortOrder(userId, CategoryType.EXPENSE);
		requireField(last < Integer.MAX_VALUE, "sortOrder", "마지막 순서가 최댓값입니다. 순서를 지정해 주세요.");
		return last + 1;
	}

	public CategoryResponse update(long userId, long id, CategoryRequest request) {
		var category = forUpdate(userId, id);
		request.requireExpenseType();
		requireField(request.sortOrder() != null, "sortOrder", "수정할 때는 정렬 순서를 입력해 주세요.");
		String name = request.name().strip();
		if (!category.getName().equals(name)) {
			requireAvailableName(userId, name);
		}
		category.revise(name, request.color(), request.sortOrder());
		return CategoryResponse.from(category);
	}

	public CategoryResponse changeActive(long userId, long id, boolean active) {
		var category = forUpdate(userId, id);
		category.changeActive(active);
		return CategoryResponse.from(category);
	}

	private Category forUpdate(long userId, long id) {
		return categories.findForUpdateByIdAndUser_IdAndType(id, userId, CategoryType.EXPENSE)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public void createDefaults(User user) {
		int sortOrder = 1;
		for (DefaultCategory category : DEFAULTS) {
			categories.save(new Category(user, CategoryType.EXPENSE, category.name(), category.color(), sortOrder++));
		}
	}

	private record DefaultCategory(String name, String color) {
	}
}
