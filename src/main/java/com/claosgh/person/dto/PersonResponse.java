package com.claosgh.person.dto;

import com.claosgh.person.Person;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"id":1,"name":"친구","active":true}
		""")
public record PersonResponse(long id, String name, boolean active) {

	public static PersonResponse from(Person person) {
		return new PersonResponse(person.getId(), person.getName(), person.isActive());
	}
}
