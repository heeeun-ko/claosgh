package com.claosgh.person.dto;

import com.claosgh.person.Person;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":1,"name":"친구","sortOrder":1,"active":true}
		""")
public record PersonResponse(long id, String name, int sortOrder, boolean active) {

	public static PersonResponse from(Person person) {
		return new PersonResponse(person.getId(), person.getName(), person.getSortOrder(), person.isActive());
	}
}
