package com.claosgh;

import java.time.LocalDate;
import java.util.Map;

import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.cardpayment.CardPayment;
import com.claosgh.category.Category;
import com.claosgh.category.CategoryType;
import com.claosgh.expense.Expense;
import com.claosgh.paymentmethod.PaymentCycle;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.paymentmethod.PaymentMethodType;
import com.claosgh.person.Person;
import com.claosgh.user.User;
import com.claosgh.user.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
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
import static com.claosgh.paymentmethod.PaymentMethodType.CASH;
import static com.claosgh.paymentmethod.PaymentMethodType.CREDIT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
class ExpenseApiIntegrationTest {

	private static final String EXPENSES = "/api/expenses";
	private static final String PAYMENTS = "/api/card-payments";
	private static final String DECEMBER = EXPENSES + "?from=2026-12-01&to=2026-12-31";
	private static final String JANUARY = PAYMENTS + "?month=2027-01";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper mapper;
	@Autowired
	private UserRepository users;
	@Autowired
	private EntityManager em;
	@Autowired
	private JdbcClient jdbc;

	private Cookie session;
	private Cookie csrf;
	private User owner;
	private Category category;
	private PaymentMethod credit;
	private Person friend;

	@BeforeAll
	void login() throws Exception {
		var token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		var login = mvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", token.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(new LoginRequest(INITIAL_EMAIL, INITIAL_PASSWORD))))
				.andExpect(status().isNoContent()).andReturn().getResponse();
		session = login.getCookie("SESSION");
		csrf = login.getCookie("XSRF-TOKEN");
	}

	@AfterAll
	void logout() throws Exception {
		mvc.perform(post("/api/auth/logout").cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
	}

	@BeforeEach
	void setUp() {
		owner = users.findByEmail(INITIAL_EMAIL).orElseThrow();
		category = save(new Category(owner, CategoryType.EXPENSE, "전자제품", "#123456", 10));
		credit = method(owner, CREDIT);
		friend = save(new Person(owner, "친구"));
	}

	@Test
	void requiresSessionAndCsrf() throws Exception {
		mvc.perform(get(DECEMBER)).andExpect(status().isUnauthorized());
		mvc.perform(get(JANUARY)).andExpect(status().isUnauthorized());
		mvc.perform(post(EXPENSES).cookie(session)).andExpect(status().isForbidden());
		mvc.perform(patch(PAYMENTS + "/1").cookie(session)).andExpect(status().isForbidden());
		mvc.perform(delete(EXPENSES + "/1").cookie(session)).andExpect(status().isForbidden());
	}

	@Test
	void creditLumpSumDefaultsToOnePaymentAndServerSetsMyAmount() throws Exception {
		var result = create(base().put("paymentMethodId", credit.getId()));
		assertThat(result.path("myAmount").asLong()).isEqualTo(100_000);
		assertThat(result.path("installmentMonths").asInt()).isOne();
		assertThat(result.path("performanceExcluded").asBoolean()).isFalse();
		assertThat(result.path("persons")).isEmpty();
		assertThat(result.path("cardPayments")).hasSize(1);
		assertThat(result.at("/cardPayments/0/amount").asLong()).isEqualTo(100_000);
		assertThat(result.at("/cardPayments/0/dueDate").asString()).isEqualTo("2027-01-14");
		assertThat(result.has("userId")).isFalse();
	}

	@ParameterizedTest
	@ValueSource(strings = {"DEBIT", "CASH", "TRANSFER", "NONE"})
	void nonCreditPurchasesHaveNoPaymentsAndRejectInstallments(String type) throws Exception {
		var body = base();
		if (!type.equals("NONE")) {
			body.put("paymentMethodId", method(owner, PaymentMethodType.valueOf(type)).getId());
		}
		var created = create(body);
		assertThat(created.path("cardPayments")).isEmpty();
		assertThat(created.path("paymentMethod").isNull()).isEqualTo(type.equals("NONE"));
		invalid(post(EXPENSES), body.put("installmentMonths", 3), "installmentMonths");
	}

	@Test
	void memoOnlyPreservesAdjustedAmountsAndAmountChangeRebuildsEveryPayment() throws Exception {
		var body = creditPurchase();
		var saved = create(body);
		long id = saved.path("id").asLong();
		var original = saved.path("cardPayments");
		assertThat(original).hasSize(3);
		assertThat(original.get(0).path("amount").asLong()).isEqualTo(33_334);
		assertThat(original.get(1).path("amount").asLong()).isEqualTo(33_333);
		assertThat(original.get(2).path("dueDate").asString()).isEqualTo("2027-03-14");

		long first = original.get(0).path("id").asLong();
		write(patch(PAYMENTS + "/" + first), Map.of("amount", 35_000))
				.andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(35_000));
		reload();
		var memo = update(id, body.put("memo", "할부 이자"));
		assertThat(memo.at("/cardPayments/0/id").asLong()).isEqualTo(first);
		assertThat(memo.at("/cardPayments/0/amount").asLong()).isEqualTo(35_000);
		assertThat(memo.path("amount").asLong()).isEqualTo(100_000);
		assertThat(memo.at("/cardPayments/1")).isEqualTo(original.get(1));

		reload();
		var revised = update(id, body.put("amount", 120_000));
		assertThat(revised.path("myAmount").asLong()).isEqualTo(120_000);
		assertThat(revised.path("cardPayments")).hasSize(3);
		for (int i = 0; i < 3; i++) {
			var row = revised.path("cardPayments").get(i);
			assertThat(row.path("id").asLong()).isNotEqualTo(original.get(i).path("id").asLong());
			assertThat(row.path("amount").asLong()).isEqualTo(40_000);
		}
		read(EXPENSES + "/" + id).andExpect(jsonPath("$.cardPayments.length()").value(3));
		write(patch(PAYMENTS + "/" + first), Map.of("amount", 1)).andExpect(status().isNotFound());
	}

	@Test
	void onlyChangesToScheduleInputsRebuildPayments() throws Exception {
		var body = creditPurchase();
		var saved = create(body);
		long id = saved.path("id").asLong();
		var original = saved.path("cardPayments");
		var other = save(new Category(owner, CategoryType.EXPENSE, "사무", "#222222", 11));
		body.put("title", "컴퓨터").put("categoryId", other.getId()).put("performanceExcluded", true);
		body.putArray("personIds").add(friend.getId());
		assertThat(update(id, body).path("cardPayments")).isEqualTo(original);

		var moved = update(id, body.put("usedDate", "2027-01-01"));
		assertThat(moved.at("/cardPayments/0/dueDate").asString()).isEqualTo("2027-02-14");
		var shorter = update(id, body.put("installmentMonths", 2));
		assertThat(shorter.path("cardPayments")).hasSize(2);
		assertThat(shorter.at("/cardPayments/0/amount").asLong()).isEqualTo(50_000);
		var changed = update(id, body.put("paymentMethodId", method(owner, CREDIT).getId()));
		assertThat(changed.at("/cardPayments/0/id")).isNotEqualTo(shorter.at("/cardPayments/0/id"));
		var cash = update(id, body.put("installmentMonths", 1).put("paymentMethodId", method(owner, CASH).getId()));
		assertThat(cash.path("cardPayments")).isEmpty();
		read(PAYMENTS + "?month=2027-02").andExpect(jsonPath("$.payments").isEmpty());
	}

	@Test
	void deletingAnExpenseCascadesToPaymentsAndLinksOnly() throws Exception {
		var body = creditPurchase();
		body.putArray("personIds").add(friend.getId());
		long id = create(body).path("id").asLong();
		reload();
		assertThat(linkCount(id)).isOne();
		assertThat(paymentCount(id)).isEqualTo(3);
		mvc.perform(delete(EXPENSES + "/" + id).cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
		reload();
		assertThat(linkCount(id)).isZero();
		assertThat(paymentCount(id)).isZero();
		assertThat(em.find(Person.class, friend.getId())).isNotNull();
		mvc.perform(get(EXPENSES + "/" + id).cookie(session)).andExpect(status().isNotFound());
	}

	@Test
	void changingCardSettingsPreservesExistingDueDates() throws Exception {
		var body = creditPurchase();
		long id = create(body).path("id").asLong();
		write(put("/api/payment-methods/" + credit.getId()), Map.of("name", "신용", "closingDay", 8,
				"paymentDay", 22, "paymentMonthOffset", 0)).andExpect(status().isOk());
		reload();
		read(EXPENSES + "/" + id).andExpect(jsonPath("$.cardPayments[0].dueDate").value("2027-01-14"));
		assertThat(update(id, body.put("memo", "기존")).at("/cardPayments/0/dueDate").asString())
				.isEqualTo("2027-01-14");
		assertThat(create(body).at("/cardPayments/0/dueDate").asString()).isEqualTo("2027-01-22");
	}

	@Test
	void listIncludesAllCompanionsAndPaymentsWithFiltersAndNewestFirst() throws Exception {
		var second = save(new Person(owner, "동료"));
		var other = save(new Category(owner, CategoryType.EXPENSE, "여가", "#333333", 11));
		var body = creditPurchase().put("usedDate", "2026-12-01");
		body.putArray("personIds").add(second.getId()).add(friend.getId());
		var first = create(body);
		var next = create(base().put("usedDate", "2026-12-31"));
		var last = create(base().put("categoryId", other.getId()).put("usedDate", "2026-12-31"));
		create(base().put("usedDate", "2027-01-01"));
		create(base().put("usedDate", "2026-11-30"));
		reload();

		var all = json(read(DECEMBER));
		assertThat(all).hasSize(3);
		assertThat(all.get(0)).isEqualTo(last);
		assertThat(all.get(1)).isEqualTo(next);
		assertThat(all.get(2)).isEqualTo(first);
		assertThat(all.at("/2/persons")).hasSize(2);
		assertThat(all.at("/2/cardPayments")).hasSize(3);
		read(DECEMBER + "&categoryId=" + category.getId()).andExpect(jsonPath("$.length()").value(2));
		read(DECEMBER + "&paymentMethodId=" + credit.getId()).andExpect(jsonPath("$.length()").value(1));
		read(DECEMBER + "&paymentMethodId=" + credit.getId() + "&categoryId=" + other.getId())
				.andExpect(jsonPath("$").isEmpty());
	}

	@ParameterizedTest(name = "{0} ~ {1} 조회 → {2}", quoteTextArguments = false)
	@CsvSource({
			"2026-01-01, 2026-12-31, 200",
			"2026-01-01, 2027-01-01, 400",
			"2028-01-01, 2028-12-31, 200",
			"2028-01-01, 2029-01-01, 400",
			"2026-12-20, 2026-12-20, 200",
			"2026-12-21, 2026-12-20, 400",
			"2028-02-29, 2029-02-28, 400"
	})
	void validatesInclusiveDateRange(String from, String to, int expected) throws Exception {
		create(base().put("usedDate", from));
		var result = mvc.perform(get(EXPENSES).cookie(session).param("from", from).param("to", to))
				.andExpect(status().is(expected));
		if (expected == 200) {
			result.andExpect(jsonPath("$.length()").value(1));
		} else {
			result.andExpect(jsonPath("$.errors[0].field").value("to"));
		}
	}

	@Test
	void monthUsesSavedDueDatesAndAdjustedAmountsWithOptionalCardFilter() throws Exception {
		var saved = create(creditPurchase());
		long paymentId = saved.at("/cardPayments/0/id").asLong();
		write(patch(PAYMENTS + "/" + paymentId), Map.of("amount", 38_000)).andExpect(status().isOk());
		var other = save(new PaymentMethod(owner, "다른 카드", CREDIT, new PaymentCycle(15, 31, 0), null, null, null));
		create(base().put("paymentMethodId", other.getId()).put("usedDate", "2027-01-15"));
		credit.changeActive(false);
		reload();

		read(JANUARY).andExpect(jsonPath("$.month").value("2027-01"))
				.andExpect(jsonPath("$.totalAmount").value(138_000))
				.andExpect(jsonPath("$.payments.length()").value(2))
				.andExpect(jsonPath("$.payments[0].expenseId").value(saved.path("id").asLong()))
				.andExpect(jsonPath("$.payments[0].installmentNo").value(1))
				.andExpect(jsonPath("$.payments[0].paymentMethodId").value(credit.getId()))
				.andExpect(jsonPath("$.payments[0].amount").value(38_000))
				.andExpect(jsonPath("$.payments[1].dueDate").value("2027-01-31"));
		read(JANUARY + "&paymentMethodId=" + credit.getId())
				.andExpect(jsonPath("$.totalAmount").value(38_000))
				.andExpect(jsonPath("$.payments.length()").value(1));
		read(PAYMENTS + "?month=2027-02").andExpect(jsonPath("$.totalAmount").value(33_333));
		read(PAYMENTS + "?month=2026-12").andExpect(jsonPath("$.totalAmount").value(0))
				.andExpect(jsonPath("$.payments").isEmpty());
	}

	@Test
	void hiddenSettingsMayBeKeptAndOmittedOptionsAreResetOnPut() throws Exception {
		var body = creditPurchase().put("memo", "기록").put("performanceExcluded", true);
		body.putArray("personIds").add(friend.getId());
		long id = create(body).path("id").asLong();
		category.changeActive(false);
		credit.changeActive(false);
		friend.changeActive(false);
		reload();

		var retained = update(id, body.put("title", "수정"));
		assertThat(retained.at("/persons/0/name").asString()).isEqualTo("친구");
		assertThat(retained.at("/paymentMethod/type").asString()).isEqualTo("CREDIT");
		var replaced = update(id, base());
		assertThat(replaced.path("persons")).isEmpty();
		assertThat(replaced.path("paymentMethod").isNull()).isTrue();
		assertThat(replaced.path("cardPayments")).isEmpty();
		assertThat(replaced.path("memo").isNull()).isTrue();
		assertThat(replaced.path("installmentMonths").asInt()).isOne();
		assertThat(replaced.path("performanceExcluded").asBoolean()).isFalse();
		write(put(EXPENSES + "/" + id), body).andExpect(status().isBadRequest());
	}

	@ParameterizedTest
	@ValueSource(strings = {"category", "income", "method", "person"})
	void rejectsNewUseOfInactiveOrIncomeSettings(String field) throws Exception {
		var body = base();
		switch (field) {
			case "category" -> category.changeActive(false);
			case "income" -> body.put("categoryId", save(new Category(owner, CategoryType.INCOME, "수입", "#222222", 1)).getId());
			case "method" -> {
				credit.changeActive(false);
				body.put("paymentMethodId", credit.getId());
			}
			case "person" -> {
				friend.changeActive(false);
				body.putArray("personIds").add(friend.getId());
			}
		}
		reload();
		write(post(EXPENSES), body).andExpect(status().isBadRequest());
	}

	@Test
	void anotherUsersExpensesSettingsAndPaymentsAreInaccessible() throws Exception {
		var other = save(new User("other-expense@example.test", "hash", "다른 사용자", null));
		var theirCategory = save(new Category(other, CategoryType.EXPENSE, "외식", "#ABCDEF", 1));
		var theirCard = method(other, CREDIT);
		var theirFriend = save(new Person(other, "지인"));
		var theirExpense = save(new Expense(other, theirCategory, theirCard, "식사", 9000,
				LocalDate.of(2026, 12, 20), 1, false, null));
		var theirPayment = save(new CardPayment(theirExpense, 1, 9000, LocalDate.of(2027, 1, 14)));
		String path = EXPENSES + "/" + theirExpense.getId();
		reload();

		read(DECEMBER).andExpect(jsonPath("$").isEmpty());
		read(JANUARY).andExpect(jsonPath("$.payments").isEmpty()).andExpect(jsonPath("$.totalAmount").value(0));
		mvc.perform(get(path).cookie(session)).andExpect(status().isNotFound());
		write(put(path), base()).andExpect(status().isNotFound());
		mvc.perform(delete(path).cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNotFound());
		write(patch(PAYMENTS + "/" + theirPayment.getId()), Map.of("amount", 123)).andExpect(status().isNotFound());
		write(post(EXPENSES), base().put("categoryId", theirCategory.getId())).andExpect(status().isNotFound());
		write(post(EXPENSES), base().put("paymentMethodId", theirCard.getId())).andExpect(status().isNotFound());
		var body = base();
		body.putArray("personIds").add(theirFriend.getId());
		write(post(EXPENSES), body).andExpect(status().isNotFound());
	}

	@ParameterizedTest
	@ValueSource(strings = {"title", "amount", "usedDate", "categoryId"})
	void rejectsMissingFields(String field) throws Exception {
		var body = base();
		body.remove(field);
		invalid(post(EXPENSES), body, field);
	}

	@ParameterizedTest
	@ValueSource(strings = {"missing", "0", "-1", "1.5"})
	void validatesPaymentAmount(String amount) throws Exception {
		long id = create(creditPurchase()).at("/cardPayments/0/id").asLong();
		var body = mapper.createObjectNode();
		if (!amount.equals("missing")) {
			body.set("amount", mapper.readTree(amount));
		}
		invalid(patch(PAYMENTS + "/" + id), body, "amount");
	}

	@Test
	void rejectsDuplicatesServerCalculatedAmountAndInvalidInstallments() throws Exception {
		var people = base();
		people.putArray("personIds").add(friend.getId()).add(friend.getId());
		invalid(post(EXPENSES), people, "personIds");
		invalid(post(EXPENSES), base().put("myAmount", 100), "myAmount");
		invalid(post(EXPENSES), base().putNull("myAmount"), "myAmount");
		invalid(post(EXPENSES), base().put("amount", 1.5), "amount");
		invalid(post(EXPENSES), creditPurchase().put("installmentMonths", 0), "installmentMonths");
		invalid(post(EXPENSES), creditPurchase().put("installmentMonths", 37), "installmentMonths");
		invalid(post(EXPENSES), creditPurchase().put("amount", 2), "amount");
	}

	@ParameterizedTest
	@ValueSource(strings = {EXPENSES, EXPENSES + "?from=2026-01-01", EXPENSES + "?to=2026-12-31",
			EXPENSES + "?from=2026-02-29&to=2026-12-31", PAYMENTS, PAYMENTS + "?month=2027-13",
			PAYMENTS + "?month=2027-01-01"})
	void rejectsMissingOrMalformedDates(String path) throws Exception {
		mvc.perform(get(path).cookie(session)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
	}

	private ObjectNode base() {
		return mapper.createObjectNode().put("title", "노트북").put("amount", 100_000)
				.put("usedDate", "2026-12-20").put("categoryId", category.getId());
	}

	private ObjectNode creditPurchase() {
		return base().put("paymentMethodId", credit.getId()).put("installmentMonths", 3);
	}

	private <T> T save(T entity) {
		em.persist(entity);
		return entity;
	}

	private PaymentMethod method(User user, PaymentMethodType type) {
		var cycle = type == CREDIT ? new PaymentCycle(31, 14, 1) : null;
		return save(new PaymentMethod(user, type.name(), type, cycle, null, null, null));
	}

	private void reload() {
		em.flush();
		em.clear();
	}

	private int linkCount(long id) {
		return jdbc.sql("select count(*) from expense_person where expense_id = ?").param(id).query(Integer.class).single();
	}

	private int paymentCount(long id) {
		return jdbc.sql("select count(*) from card_payment where expense_id = ?").param(id).query(Integer.class).single();
	}

	private JsonNode create(ObjectNode body) throws Exception {
		return json(write(post(EXPENSES), body).andExpect(status().isCreated()));
	}

	private JsonNode update(long id, ObjectNode body) throws Exception {
		return json(write(put(EXPENSES + "/" + id), body).andExpect(status().isOk()));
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
