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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static com.claosgh.PostgresTestConfiguration.INITIAL_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
		var docs = apiDocs();
		var paths = docs.path("paths");
		assertThat(paths.path("/api/auth/csrf").path("get").path("summary").asString()).isEqualTo("CSRF 토큰 발급");
		assertThat(paths.path("/api/auth/csrf").path("get").has("parameters")).isFalse();
		assertThat(paths.path("/api/auth/login").at("/post/responses/204").isObject()).isTrue();
		var signup = paths.path("/api/auth/signup").at("/post/responses");
		assertThat(signup.propertyNames()).contains("201", "400", "403", "409").doesNotContain("401");
		assertThat(docs.at("/components/schemas/SignupRequest/properties").propertyNames())
				.containsExactlyInAnyOrder("email", "password", "name", "birthday");
		assertThat(paths.path("/api/auth/logout").at("/post/responses/204").isObject()).isTrue();
		assertThat(paths.path("/api/auth/me").at("/get/summary").asString()).isEqualTo("내 정보 조회");
		assertThat(paths.path("/api/categories/{id}").at("/delete/responses/204").isObject()).isTrue();
		for (String path : new String[]{"/api/categories", "/api/payment-methods", "/api/persons"}) {
			assertThat(paths.path(path).at("/get/parameters")).hasSize(path.equals("/api/categories") ? 2 : 1);
			assertThat(paths.path(path).at("/get/parameters/0/name").asString()).isEqualTo("includeInactive");
			assertThat(paths.path(path).at("/post/responses/201").isObject()).isTrue();
			assertThat(paths.path(path + "/{id}").at("/put/summary").asString()).contains("수정");
			assertThat(paths.path(path + "/{id}/active").at("/patch/summary").asString()).contains("숨기기");
			var order = paths.path(path + "/order").path("patch");
			assertThat(order.path("summary").asString()).contains("순서 변경");
			assertThat(order.path("responses").propertyNames()).contains("204", "400", "401", "403", "409");
		}
	}

	@Test
	void documentsIncomeAndRunsItsExampleWithSwaggerCookies() throws Exception {
		var docs = apiDocs();
		var paths = docs.path("paths");
		var type = paths.path("/api/categories").at("/get/parameters/1");
		assertThat(type.path("name").asString()).isEqualTo("type");
		assertThat(type.at("/schema/default").asString()).isEqualTo("EXPENSE");
		assertThat(type.at("/schema/enum").toString()).contains("EXPENSE", "INCOME");
		var incomes = paths.path("/api/incomes");
		assertThat(incomes.at("/get/parameters")).hasSize(4);
		assertThat(incomes.at("/post/responses").propertyNames()).contains("201", "400", "401", "403", "404");
		var detail = paths.path("/api/incomes/{id}");
		assertThat(detail.at("/get/responses/200").isObject()).isTrue();
		assertThat(detail.at("/put/responses/200").isObject()).isTrue();
		assertThat(detail.at("/delete/responses/204").isObject()).isTrue();
		var schemas = docs.at("/components/schemas");
		assertThat(schemas.at("/CalendarResponse/example/totalIncome").asLong()).isEqualTo(3_000_000);
		assertThat(schemas.at("/CalendarResponse/example/incomeDays/0/amount").asLong()).isEqualTo(3_000_000);

		var login = loginFromSwaggerPage();
		var csrf = login.getCookie("XSRF-TOKEN");
		var session = login.getCookie("SESSION");
		var categories = mvc.perform(get("/api/categories?type=INCOME").cookie(session))
				.andExpect(status().isOk()).andReturn().getResponse();
		var methods = mvc.perform(get("/api/payment-methods").cookie(session))
				.andExpect(status().isOk()).andReturn().getResponse();
		var body = (ObjectNode) schemas.at("/IncomeRequest/example");
		body.put("categoryId", mapper.readTree(categories.getContentAsByteArray()).at("/0/id").asLong());
		body.put("paymentMethodId", mapper.readTree(methods.getContentAsByteArray()).at("/1/id").asLong());
		var created = mvc.perform(post("/api/incomes").cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(body)))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.category.name").value("월급"))
				.andExpect(jsonPath("$.paymentMethod.type").value("TRANSFER"))
				.andReturn().getResponse();
		long id = mapper.readTree(created.getContentAsByteArray()).path("id").asLong();
		mvc.perform(get("/api/calendar?month=2026-12").cookie(session))
				.andExpect(status().isOk()).andExpect(jsonPath("$.totalIncome").value(3_000_000));
		mvc.perform(delete("/api/incomes/{id}", id).cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
		mvc.perform(post("/api/auth/logout").cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
	}

	@Test
	void documentsExpenseAndCardPaymentRequests() throws Exception {
		var docs = apiDocs();
		var paths = docs.path("paths");
		var expenses = paths.path("/api/expenses");
		assertThat(expenses.at("/get/parameters")).hasSize(4);
		assertThat(expenses.at("/post/responses/201").isObject()).isTrue();
		assertThat(expenses.at("/post/responses/404").isObject()).isTrue();
		var detail = paths.path("/api/expenses/{id}");
		assertThat(detail.at("/get/responses/200").isObject()).isTrue();
		assertThat(detail.at("/put/responses/200").isObject()).isTrue();
		assertThat(detail.at("/delete/responses/204").isObject()).isTrue();
		var month = paths.path("/api/card-payments").at("/get/parameters/0");
		assertThat(month.path("name").asString()).isEqualTo("month");
		assertThat(month.path("required").asBoolean()).isTrue();
		assertThat(month.at("/schema/type").asString()).isEqualTo("string");
		assertThat(paths.path("/api/card-payments/{id}").at("/patch/responses/200").isObject()).isTrue();
		var schemas = docs.at("/components/schemas");
		assertThat(schemas.at("/ExpenseRequest/properties").has("myAmount")).isFalse();
		assertThat(schemas.at("/ExpenseRequest/example/installmentMonths").asInt()).isEqualTo(3);
		assertThat(schemas.at("/ExpenseResponse/example/cardPayments")).hasSize(3);
		assertThat(schemas.at("/MonthlyCardPaymentsResponse/example/totalAmount").asLong()).isEqualTo(405000);
	}

	@Test
	void documentsMonthlyCalendarAndCardSummary() throws Exception {
		var docs = apiDocs();
		for (String path : new String[]{"/api/calendar", "/api/cards/summary"}) {
			var operation = docs.path("paths").path(path).path("get");
			assertThat(operation.path("parameters")).hasSize(1);
			var month = operation.at("/parameters/0");
			assertThat(month.path("name").asString()).isEqualTo("month");
			assertThat(month.path("required").asBoolean()).isTrue();
			assertThat(month.path("example").asString()).isEqualTo("2026-12");
			assertThat(operation.path("responses").propertyNames()).contains("200", "400", "401");
		}
		var schemas = docs.at("/components/schemas");
		assertThat(schemas.at("/CalendarResponse/example/days/0/spent").asLong()).isEqualTo(1_200_000);
		assertThat(schemas.at("/CardSummaryResponse/example/cards/0/dueNextMonth/amount").asLong()).isEqualTo(400_000);
	}

	private MockHttpServletResponse loginFromSwaggerPage() throws Exception {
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
		return mvc.perform(post("/api/auth/login").cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(new LoginRequest(INITIAL_EMAIL, INITIAL_PASSWORD))))
				.andExpect(status().isNoContent()).andReturn().getResponse();
	}

	@Test
	void swaggerCookieSupportsLoginAndAllPaymentMethodExamples() throws Exception {
		var login = loginFromSwaggerPage();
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

	@Test
	void runsSwaggerExpenseExampleAndRollsBackInvalidReplacement() throws Exception {
		var login = loginFromSwaggerPage();
		var csrf = login.getCookie("XSRF-TOKEN");
		var session = login.getCookie("SESSION");
		var docs = apiDocs();
		var card = docs.path("paths").path("/api/payment-methods")
				.at("/post/requestBody/content/application~1json/examples/신용카드/value");
		var createdCard = mvc.perform(post("/api/payment-methods").cookie(session, csrf)
						.header("X-XSRF-TOKEN", csrf.getValue()).contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(card)))
				.andExpect(status().isCreated()).andReturn().getResponse();
		var categories = mvc.perform(get("/api/categories").cookie(session))
				.andExpect(status().isOk()).andReturn().getResponse();
		var body = (ObjectNode) docs.at("/components/schemas/ExpenseRequest/example");
		body.put("paymentMethodId", mapper.readTree(createdCard.getContentAsByteArray()).path("id").asLong());
		body.put("categoryId", mapper.readTree(categories.getContentAsByteArray()).at("/0/id").asLong());
		var created = mvc.perform(post("/api/expenses").cookie(session, csrf)
						.header("X-XSRF-TOKEN", csrf.getValue()).contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(body)))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.cardPayments[0].amount").value(400000))
				.andExpect(jsonPath("$.cardPayments[0].dueDate").value("2027-01-14"))
				.andReturn().getResponse();
		var original = mapper.readTree(created.getContentAsByteArray());
		String path = "/api/expenses/" + original.path("id").asLong();
		body.put("amount", 300000).putArray("personIds").add(Long.MAX_VALUE);
		mvc.perform(put(path).cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(body)))
				.andExpect(status().isNotFound());
		var unchanged = mvc.perform(get(path).cookie(session)).andExpect(status().isOk()).andReturn().getResponse();
		assertThat(mapper.readTree(unchanged.getContentAsByteArray())).isEqualTo(original);
		mvc.perform(delete(path).cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
		mvc.perform(post("/api/auth/logout").cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
	}

	private JsonNode apiDocs() throws Exception {
		var response = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse();
		return mapper.readTree(response.getContentAsByteArray());
	}
}
