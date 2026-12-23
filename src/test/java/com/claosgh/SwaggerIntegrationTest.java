package com.claosgh;

import java.nio.charset.StandardCharsets;

import com.claosgh.auth.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static com.claosgh.PostgresTestConfiguration.INITIAL_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@ActiveProfiles("local")
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class SwaggerIntegrationTest {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper mapper;

	@Test
	void documentsAuthenticationAndSettingsWithoutExposingInternalParameters() throws Exception {
		var paths = apiDocs().path("paths");
		assertThat(paths.path("/api/auth/csrf").path("get").path("summary").asString()).isEqualTo("CSRF 토큰 발급");
		assertThat(paths.path("/api/auth/csrf").path("get").has("parameters")).isFalse();
		assertThat(paths.path("/api/auth/login").at("/post/responses/204").isObject()).isTrue();
		assertThat(paths.path("/api/auth/logout").at("/post/responses/204").isObject()).isTrue();
		assertThat(paths.path("/api/auth/me").at("/get/summary").asString()).isEqualTo("내 정보 조회");
		for (String path : new String[]{"/api/categories", "/api/payment-methods", "/api/persons"}) {
			assertThat(paths.path(path).at("/get/parameters")).hasSize(1);
			assertThat(paths.path(path).at("/get/parameters/0/name").asString()).isEqualTo("includeInactive");
			assertThat(paths.path(path).at("/post/responses/201").isObject()).isTrue();
			assertThat(paths.path(path + "/{id}").at("/put/summary").asString()).contains("수정");
			assertThat(paths.path(path + "/{id}/active").at("/patch/summary").asString()).contains("숨기기");
		}
	}

	@Test
	void swaggerCookieSupportsLoginAndAllPaymentMethodExamples() throws Exception {
		var page = mvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isOk())
				.andExpect(cookie().httpOnly("XSRF-TOKEN", false))
				.andExpect(cookie().doesNotExist("SESSION"))
				.andReturn().getResponse();
		var initializer = mvc.perform(get("/swagger-ui/swagger-initializer.js"))
				.andExpect(status().isOk()).andReturn().getResponse();
		assertThat(initializer.getContentAsString(StandardCharsets.UTF_8))
				.contains("requestInterceptor", "XSRF-TOKEN", "X-XSRF-TOKEN");

		var csrf = page.getCookie("XSRF-TOKEN");
		var login = mvc.perform(post("/api/auth/login").cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(new LoginRequest(INITIAL_EMAIL, INITIAL_PASSWORD))))
				.andExpect(status().isNoContent()).andReturn().getResponse();
		var nextCsrf = login.getCookie("XSRF-TOKEN");
		var session = login.getCookie("SESSION");

		var examples = apiDocs().path("paths").path("/api/payment-methods")
				.at("/post/requestBody/content/application~1json/examples");
		assertThat(examples.propertyNames()).containsExactlyInAnyOrder("신용카드", "체크카드", "계좌이체", "현금");
		for (var example : examples) {
			var body = example.path("value");
			mvc.perform(post("/api/payment-methods").cookie(session, nextCsrf)
							.header("X-XSRF-TOKEN", nextCsrf.getValue())
							.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(body)))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.type").value(body.path("type").asString()));
		}
		mvc.perform(post("/api/auth/logout").cookie(session, nextCsrf).header("X-XSRF-TOKEN", nextCsrf.getValue()))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/auth/me").cookie(session)).andExpect(status().isUnauthorized());
	}

	private JsonNode apiDocs() throws Exception {
		var response = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse();
		return mapper.readTree(response.getContentAsByteArray());
	}
}
