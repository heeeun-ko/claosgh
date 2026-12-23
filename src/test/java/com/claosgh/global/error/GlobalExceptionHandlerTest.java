package com.claosgh.global.error;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

	private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TestController())
			.setControllerAdvice(new GlobalExceptionHandler())
			.build();

	@Test
	void validationErrorsIncludeFieldAndMessage() throws Exception {
		mvc.perform(post("/input").contentType(MediaType.APPLICATION_JSON).content("{\"amount\":0}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("입력값을 확인해 주세요."))
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors[0].field").value("amount"))
				.andExpect(jsonPath("$.errors[0].message").value("1원 이상 입력해 주세요."));
	}

	@Test
	void invalidJsonValueIdentifiesTheField() throws Exception {
		mvc.perform(post("/input").contentType(MediaType.APPLICATION_JSON).content("{\"amount\":\"invalid\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors[0].field").value("amount"));
	}

	@Test
	void missingAndInvalidParametersIdentifyTheField() throws Exception {
		mvc.perform(get("/input"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("id"));

		mvc.perform(get("/input").param("id", "invalid"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("id"));
	}

	@Test
	void businessErrorsUseTheirOwnStatusAndCode() throws Exception {
		mvc.perform(get("/input").param("id", "1"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));

		mvc.perform(post("/input").contentType(MediaType.APPLICATION_JSON).content("{\"amount\":1}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DUPLICATE_NAME"));
	}

	@TestComponent
	@RestController
	static class TestController {

		@GetMapping("/input")
		void find(@RequestParam long id) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}

		@PostMapping("/input")
		void create(@Valid @RequestBody Input input) {
			throw new BusinessException(ErrorCode.DUPLICATE_NAME);
		}
	}

	record Input(@Min(value = 1, message = "1원 이상 입력해 주세요.") long amount) {
	}
}
