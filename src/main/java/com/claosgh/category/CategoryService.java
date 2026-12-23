package com.claosgh.category;

import java.util.List;

import com.claosgh.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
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

	@Transactional
	public void createDefaults(User user) {
		int sortOrder = 1;
		for (DefaultCategory category : DEFAULTS) {
			categories.save(new Category(user, CategoryType.EXPENSE, category.name(), category.color(), sortOrder++));
		}
	}

	private record DefaultCategory(String name, String color) {
	}
}
