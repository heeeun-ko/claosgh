package com.claosgh.category;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":10,"type":"EXPENSE","name":"운동","color":"#22C55E","sortOrder":10,"active":true}
		""")
public record CategoryResponse(
		long id, CategoryType type, String name, String color, int sortOrder, boolean active) {

	static CategoryResponse from(Category category) {
		return new CategoryResponse(category.getId(), category.getType(), category.getName(),
				category.getColor(), category.getSortOrder(), category.isActive());
	}
}
