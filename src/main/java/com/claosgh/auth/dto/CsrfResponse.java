package com.claosgh.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = """
		{"headerName":"X-XSRF-TOKEN","token":"example-csrf-token"}
		""")
public record CsrfResponse(String headerName, String token) {
}
