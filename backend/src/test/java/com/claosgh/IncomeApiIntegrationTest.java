package com.claosgh;

import java.time.LocalDate;
import java.util.Map;

import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.category.Category;
import com.claosgh.category.CategoryType;
import com.claosgh.income.Income;
import com.claosgh.paymentmethod.PaymentCycle;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.paymentmethod.PaymentMethodType;
import com.claosgh.user.User;
import com.claosgh.user.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static com.claosgh.PostgresTestConfiguration.INITIAL_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("prod")
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
class IncomeApiIntegrationTest {

	private static final String INCOMES = "/api/incomes";
	private static final String DECEMBER = INCOMES + "?from=2026-12-01&to=2026-12-31";
	private static final String CALENDAR = "/api/calendar?month=2026-12";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper mapper;
	@Autowired
	private UserRepository users;
	@Autowired
	private EntityManager em;

	private Cookie session;
	private Cookie csrf;
	private long salary;
	private long bonus;
	private long food;
	private long cash;
	private long transfer;

	@BeforeAll
	void login() throws Exception {
		var token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		var login = mvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", token.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(new LoginRequest(INITIAL_EMAIL, INITIAL_PASSWORD))))
				.andExpect(status().isNoContent()).andReturn().getResponse();
		session = login.getCookie("SESSION");
		csrf = login.getCookie("XSRF-TOKEN");
		var categories = json(read("/api/categories?type=INCOME"));
		salary = categories.at("/0/id").asLong();
		bonus = categories.at("/1/id").asLong();
		food = json(read("/api/categories")).at("/0/id").asLong();
		var methods = json(read("/api/payment-methods"));
		cash = methods.at("/0/id").asLong();
		transfer = methods.at("/1/id").asLong();
	}

	@AfterAll
	void logout() throws Exception {
		mvc.perform(post("/api/auth/logout").cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
	}

	@Test
	void requiresSessionAndCsrfForIncomeWrites() throws Exception {
		mvc.perform(get(DECEMBER)).andExpect(status().isUnauthorized());
		mvc.perform(get(INCOMES + "/1")).andExpect(status().isUnauthorized());
		for (var request : new MockHttpServletRequestBuilder[]{post(INCOMES), put(INCOMES + "/1"), delete(INCOMES + "/1")}) {
			mvc.perform(request.cookie(session)).andExpect(status().isForbidden())
					.andExpect(jsonPath("$.code").value("CSRF_INVALID"));
		}
	}

	@Test
	void createsReadsReplacesAndDeletesWithOptionalFields() throws Exception {
		var body = base().put("paymentMethodId", transfer).put("memo", "세후 입금액");
		var created = json(write(post(INCOMES), body).andExpect(status().isCreated())
				.andExpect(jsonPath("$.title").value("12월 급여"))
				.andExpect(jsonPath("$.amount").value(3_000_000))
				.andExpect(jsonPath("$.receivedDate").value("2026-12-25"))
				.andExpect(jsonPath("$.category.name").value("월급"))
				.andExpect(jsonPath("$.paymentMethod.type").value("TRANSFER"))
				.andExpect(jsonPath("$.memo").value("세후 입금액"))
				.andExpect(jsonPath("$.userId").doesNotHaveJsonPath()));
		String path = INCOMES + "/" + created.path("id").asLong();
		reload();
		assertThat(json(read(path))).isEqualTo(created);
		assertThat(json(read(DECEMBER)).get(0)).isEqualTo(created);
		var replacement = base().put("amount", 500_000).put("title", "보너스").put("categoryId", bonus)
				.put("receivedDate", "2027-01-01");
		var updated = json(write(put(path), replacement).andExpect(status().isOk())
				.andExpect(jsonPath("$.category.name").value("상여금"))
				.andExpect(jsonPath("$.paymentMethod").isEmpty()).andExpect(jsonPath("$.memo").isEmpty()));
		reload();
		assertThat(json(read(path))).isEqualTo(updated);
		read(DECEMBER).andExpect(jsonPath("$").isEmpty());
		read(CALENDAR).andExpect(jsonPath("$.totalIncome").value(0)).andExpect(jsonPath("$.incomeDays").isEmpty());
		read("/api/calendar?month=2027-01").andExpect(jsonPath("$.totalIncome").value(500_000));
		write(delete(path), null).andExpect(status().isNoContent());
		reload();
		mvc.perform(get(path).cookie(session)).andExpect(status().isNotFound());
		read("/api/calendar?month=2027-01").andExpect(jsonPath("$.totalIncome").value(0));
	}

	@Test
	void includesBothEndpointsOrdersByDateThenIdAndFiltersBySetting() throws Exception {
		long first = create(base().put("receivedDate", "2026-12-01").put("paymentMethodId", cash));
		long second = create(base().put("receivedDate", "2026-12-31").put("paymentMethodId", transfer));
		long third = create(base().put("receivedDate", "2026-12-31").put("categoryId", bonus));
		create(base().put("receivedDate", "2027-01-01"));
		reload();
		read(DECEMBER).andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[0].id").value(third))
				.andExpect(jsonPath("$[1].id").value(second))
				.andExpect(jsonPath("$[2].id").value(first))
				.andExpect(jsonPath("$[2].paymentMethod.type").value("CASH"));
		read(DECEMBER + "&categoryId=" + bonus).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(third));
		read(DECEMBER + "&paymentMethodId=" + transfer).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(second));
		read(DECEMBER + "&categoryId=" + bonus + "&paymentMethodId=" + transfer).andExpect(jsonPath("$").isEmpty());
		read(INCOMES + "?from=2026-12-31&to=2026-12-31").andExpect(jsonPath("$.length()").value(2));
		read(INCOMES + "?from=2028-01-01&to=2028-12-31").andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void calendarGroupsIncomeIndependentlyOfSpendingAndCardActivity() throws Exception {
		write(post("/api/expenses"), Map.of("categoryId", food, "title", "점심", "amount", 8_000, "usedDate", "2026-12-25"))
				.andExpect(status().isCreated());
		var spending = json(read(CALENDAR));
		var cards = json(read("/api/cards/summary?month=2026-12"));
		create(base().put("receivedDate", "2026-11-30"));
		create(base().put("amount", 1).put("receivedDate", "2026-12-01"));
		create(base().put("paymentMethodId", transfer));
		create(base().put("amount", 100_000).put("categoryId", bonus).put("paymentMethodId", cash));
		create(base().put("amount", 2).put("receivedDate", "2026-12-31"));
		create(base().put("receivedDate", "2027-01-01"));
		reload();
		var calendar = json(read(CALENDAR).andExpect(jsonPath("$.totalIncome").value(3_100_003))
				.andExpect(jsonPath("$.incomeDays.length()").value(3))
				.andExpect(jsonPath("$.incomeDays[0].date").value("2026-12-01"))
				.andExpect(jsonPath("$.incomeDays[1].date").value("2026-12-25"))
				.andExpect(jsonPath("$.incomeDays[1].amount").value(3_100_000))
				.andExpect(jsonPath("$.incomeDays[1].count").value(2))
				.andExpect(jsonPath("$.incomeDays[2].date").value("2026-12-31"))
				.andExpect(jsonPath("$.totalSpent").value(8_000)));
		assertThat(calendar.path("days")).isEqualTo(spending.path("days"));
		assertThat(calendar.path("cardPayments")).isEqualTo(spending.path("cardPayments"));
		assertThat(json(read("/api/cards/summary?month=2026-12"))).isEqualTo(cards);
	}

	@Test
	void otherUsersIncomeAndSettingsAreInaccessible() throws Exception {
		var other = users.save(new User("income-other@example.test", "test-hash", "다른 사용자", null));
		var category = new Category(other, CategoryType.INCOME, "월급", "#123456", 1);
		var method = new PaymentMethod(other, "현금", PaymentMethodType.CASH, null, null, null, null);
		em.persist(category);
		em.persist(method);
		var income = new Income(other, category, method, "다른 수입", 50_000, LocalDate.of(2026, 12, 1), null);
		em.persist(income);
		reload();
		String path = INCOMES + "/" + income.getId();
		read(DECEMBER).andExpect(jsonPath("$").isEmpty());
		read(CALENDAR).andExpect(jsonPath("$.totalIncome").value(0)).andExpect(jsonPath("$.incomeDays").isEmpty());
		mvc.perform(get(path).cookie(session)).andExpect(status().isNotFound());
		write(put(path), base()).andExpect(status().isNotFound());
		write(delete(path), null).andExpect(status().isNotFound());
		write(post(INCOMES), base().put("categoryId", category.getId())).andExpect(status().isNotFound());
		write(post(INCOMES), base().put("paymentMethodId", method.getId())).andExpect(status().isNotFound());
		write(patch("/api/categories/{id}/active?type=INCOME", category.getId()), Map.of("active", false))
				.andExpect(status().isNotFound());
	}

	@Test
	void hiddenSettingsRemainOnPreviousIncomeButCannotBeSelected() throws Exception {
		var body = base().put("paymentMethodId", transfer);
		long id = create(body);
		long other = create(base().put("categoryId", bonus));
		write(patch("/api/categories/{id}/active?type=INCOME", salary), Map.of("active", false))
				.andExpect(status().isOk());
		write(patch("/api/payment-methods/{id}/active", transfer), Map.of("active", false))
				.andExpect(status().isOk());
		reload();
		write(put(INCOMES + "/" + id), body.put("amount", 42_000)).andExpect(status().isOk())
				.andExpect(jsonPath("$.paymentMethod.id").value(transfer))
				.andExpect(jsonPath("$.category.id").value(salary));
		invalid(post(INCOMES), base(), "categoryId");
		invalid(put(INCOMES + "/" + other), base(), "categoryId");
		var invalidMethod = base().put("categoryId", bonus).put("paymentMethodId", transfer);
		invalid(post(INCOMES), invalidMethod, "paymentMethodId");
		invalid(put(INCOMES + "/" + other), invalidMethod, "paymentMethodId");
		reload();
		read(INCOMES + "/" + id).andExpect(jsonPath("$.amount").value(42_000));
		read(CALENDAR).andExpect(jsonPath("$.totalIncome").value(3_042_000));
	}

	@Test
	void rejectsExpenseCategoryAndBothCardTypesWithoutChangingExistingIncome() throws Exception {
		var owner = users.findByEmail(INITIAL_EMAIL).orElseThrow();
		long id = create(base().put("paymentMethodId", cash));
		invalid(post(INCOMES), base().put("categoryId", food), "categoryId");
		for (var type : new PaymentMethodType[]{PaymentMethodType.CREDIT, PaymentMethodType.DEBIT}) {
			var cycle = type == PaymentMethodType.CREDIT ? new PaymentCycle(31, 14, 1) : null;
			var method = new PaymentMethod(owner, type.name(), type, cycle, null, null, null);
			em.persist(method);
			var body = base().put("amount", 100).put("paymentMethodId", method.getId());
			invalid(post(INCOMES), body, "paymentMethodId");
			invalid(put(INCOMES + "/" + id), body, "paymentMethodId");
		}
		reload();
		read(DECEMBER).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].amount").value(3_000_000))
				.andExpect(jsonPath("$[0].paymentMethod.id").value(cash));
	}

	@ParameterizedTest
	@ValueSource(strings = {"title", "amount", "receivedDate", "categoryId"})
	void requiredFieldsCannotBeOmitted(String field) throws Exception {
		var body = base();
		body.remove(field);
		invalid(post(INCOMES), body, field);
	}

	@Test
	void rejectsInvalidAmountsDatesAndSettings() throws Exception {
		invalid(post(INCOMES), base().put("title", "   "), "title");
		invalid(post(INCOMES), base().put("title", "a".repeat(256)), "title");
		invalid(post(INCOMES), base().put("amount", 0), "amount");
		invalid(post(INCOMES), base().put("amount", -1), "amount");
		invalid(post(INCOMES), base().put("amount", 1.5), "amount");
		invalid(post(INCOMES), base().put("receivedDate", "2026-02-29"), "receivedDate");
		invalid(post(INCOMES), base().put("categoryId", 0), "categoryId");
		invalid(post(INCOMES), base().put("paymentMethodId", -1), "paymentMethodId");
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "?from=2026-01-01", "?to=2026-12-31", "?from=2026-02-29&to=2026-12-31",
			"?from=2026-01-01&to=2027-01-01", "?from=2026-01-02&to=2026-01-01"})
	void rejectsInvalidPeriods(String query) throws Exception {
		mvc.perform(get(INCOMES + query).cookie(session)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
	}

	private ObjectNode base() {
		return mapper.createObjectNode().put("title", " 12월 급여 ").put("amount", 3_000_000)
				.put("receivedDate", "2026-12-25").put("categoryId", salary);
	}

	private long create(ObjectNode body) throws Exception {
		return json(write(post(INCOMES), body).andExpect(status().isCreated())).path("id").asLong();
	}

	private void reload() {
		em.flush();
		em.clear();
	}

	private ResultActions read(String path) throws Exception {
		return mvc.perform(get(path).cookie(session)).andExpect(status().isOk());
	}

	private ResultActions write(MockHttpServletRequestBuilder request, Object body) throws Exception {
		return mvc.perform(request.cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue())
				.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(body)));
	}

	private void invalid(MockHttpServletRequestBuilder request, ObjectNode body, String field) throws Exception {
		write(request, body).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors[0].field").value(field));
	}

	private JsonNode json(ResultActions result) throws Exception {
		return mapper.readTree(result.andReturn().getResponse().getContentAsByteArray());
	}
}
