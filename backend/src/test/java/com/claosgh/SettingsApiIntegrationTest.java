package com.claosgh;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.cardpayment.CardPayment;
import com.claosgh.category.Category;
import com.claosgh.category.CategoryType;
import com.claosgh.expense.Expense;
import com.claosgh.expense.ExpensePerson;
import com.claosgh.global.error.BusinessException;
import com.claosgh.income.Income;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.paymentmethod.PaymentMethodType;
import com.claosgh.person.Person;
import com.claosgh.user.User;
import com.claosgh.user.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static com.claosgh.PostgresTestConfiguration.INITIAL_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
class SettingsApiIntegrationTest {

	private static final String CATEGORIES = "/api/categories";
	private static final String METHODS = "/api/payment-methods";
	private static final String PERSONS = "/api/persons";
	private static final String CREDIT = """
			{"name":"신용","type":"CREDIT","closingDay":31,"paymentDay":14,"paymentMonthOffset":1,
			 "performanceTarget":200000,"performanceBenefit":"할인","annualFee":15000,"annualFeeMonth":2,"annualFeeDay":29}
			""";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper mapper;
	@Autowired
	private UserRepository users;
	@Autowired
	private EntityManager entityManager;

	private Cookie session;
	private Cookie csrf;

	@BeforeAll
	void login() throws Exception {
		var token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		var response = mvc.perform(post("/api/auth/login")
						.cookie(token).header("X-XSRF-TOKEN", token.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(new LoginRequest(INITIAL_EMAIL, INITIAL_PASSWORD))))
				.andExpect(status().isNoContent()).andReturn().getResponse();
		session = response.getCookie("SESSION");
		csrf = response.getCookie("XSRF-TOKEN");
	}

	@AfterAll
	void logout() throws Exception {
		mvc.perform(post("/api/auth/logout").cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue()))
				.andExpect(status().isNoContent());
	}

	@ParameterizedTest
	@ValueSource(strings = {CATEGORIES, METHODS, PERSONS})
	void requiresLoginAndCsrf(String path) throws Exception {
		mvc.perform(get(path)).andExpect(status().isUnauthorized());
		mvc.perform(patch(path + "/order").cookie(session).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
		mvc.perform(post(path).cookie(session).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("CSRF_INVALID"));
	}

	@ParameterizedTest
	@ValueSource(strings = {CATEGORIES, METHODS, PERSONS})
	void reordersOnlyActiveSettingsAndAppendsAfterTheLastSlot(String path) throws Exception {
		if (path.equals(PERSONS)) {
			create(path, "{\"name\":\"동행\"}");
			create(path, "{\"name\":\"동행\"}");
			create(path, "{\"name\":\"친구\"}");
		} else if (path.equals(METHODS)) {
			create(path, CREDIT);
		}
		var original = ids(path, true);
		long hidden = original.get(1);
		changeActive(path, hidden, false);
		var requested = ids(path, false);
		Collections.reverse(requested);
		reorder(path, requested).andExpect(status().isNoContent());
		entityManager.flush();
		entityManager.clear();
		assertThat(ids(path, false)).containsExactlyElementsOf(requested);
		requested.add(1, hidden);
		assertThat(ids(path, true)).containsExactlyElementsOf(requested);
		changeActive(path, hidden, true);
		assertThat(ids(path, false)).containsExactlyElementsOf(requested);
		if (path.equals(METHODS)) {
			list(path, true).andExpect(jsonPath("$[0].performanceBenefit").value("할인"))
					.andExpect(jsonPath("$[0].annualFee").value(15000));
		}
		changeActive(path, requested.getLast(), false);
		String body = path.equals(CATEGORIES) ? "{\"name\":\"운동\",\"color\":\"#123456\"}"
				: path.equals(METHODS) ? "{\"name\":\"새 결제\",\"type\":\"CASH\"}" : "{\"name\":\"새 동행\"}";
		write(post(path), body).andExpect(status().isCreated())
				.andExpect(jsonPath("$.sortOrder").value(original.size() + 1));
	}

	@ParameterizedTest
	@ValueSource(strings = {CATEGORIES, METHODS, PERSONS})
	void rejectsInvalidOrStaleOrderWithoutChangingTheList(String path) throws Exception {
		if (path.equals(PERSONS)) {
			create(path, "{\"name\":\"동행\"}");
			create(path, "{\"name\":\"친구\"}");
		}
		var original = ids(path, true);
		reorder(path, List.of()).andExpect(status().isBadRequest());
		var changed = new ArrayList<>(original);
		changed.set(0, changed.getLast());
		reorder(path, changed).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("ids"));
		changed.set(0, Long.MAX_VALUE);
		reorder(path, changed).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SETTINGS_CHANGED"));
		reorder(path, original.subList(1, original.size())).andExpect(status().isConflict());
		changeActive(path, original.getFirst(), false);
		reorder(path, original.reversed()).andExpect(status().isConflict());
		entityManager.flush();
		entityManager.clear();
		assertThat(ids(path, true)).containsExactlyElementsOf(original);
	}

	@Test
	void reordersTiedExpenseCategoriesWithoutChangingIncomeOrAnotherUser() throws Exception {
		var owner = users.findByEmail(INITIAL_EMAIL).orElseThrow();
		var other = users.save(new User("other@example.test", "test-hash", "다른 사용자", null));
		var income = new Category(owner, CategoryType.INCOME, "추가 수입", "#123456", 77);
		var foreign = new Category(other, CategoryType.EXPENSE, "친구", "#123456", 88);
		entityManager.persist(income);
		entityManager.persist(foreign);
		long tied = create(CATEGORIES, "{\"name\":\"운동\",\"color\":\"#123456\",\"sortOrder\":1}");
		var requested = ids(CATEGORIES, false);
		Collections.swap(requested, 0, 1);
		assertThat(requested.getFirst()).isEqualTo(tied);
		reorder(CATEGORIES, requested).andExpect(status().isNoContent());
		entityManager.flush();
		entityManager.clear();
		assertThat(ids(CATEGORIES, false)).containsExactlyElementsOf(requested);
		assertThat(entityManager.find(Category.class, income.getId()).getSortOrder()).isEqualTo(77);
		assertThat(entityManager.find(Category.class, foreign.getId()).getSortOrder()).isEqualTo(88);
	}

	@Test
	void incomeCategorySettingsAreIndependentOfExpenses() throws Exception {
		String income = CATEGORIES + "?type=INCOME";
		var expenses = ids(CATEGORIES, true);
		String body = """
				{"name":"식비","type":"INCOME","color":"#123456"}
				""";
		long id = create(CATEGORIES, body);
		list(income, false).andExpect(jsonPath("$[4].sortOrder").value(5))
				.andExpect(jsonPath("$[4].type").value("INCOME"));
		write(post(CATEGORIES), body).andExpect(status().isConflict());
		write(put(CATEGORIES + "/" + id), """
				{"name":"환급","type":"INCOME","color":"#ABCDEF","sortOrder":7}
				""").andExpect(status().isOk()).andExpect(jsonPath("$.name").value("환급"));
		var reversed = ids(income, false).reversed();
		write(patch(CATEGORIES + "/order?type=INCOME"), mapper.writeValueAsString(Map.of("ids", reversed)))
				.andExpect(status().isNoContent());
		assertThat(ids(income, false)).containsExactlyElementsOf(reversed);
		String active = CATEGORIES + "/" + id + "/active?type=INCOME";
		write(patch(active), """
				{"active":false}
				""").andExpect(status().isOk());
		assertThat(ids(income, false)).doesNotContain(id);
		assertThat(ids(income, true)).contains(id);
		write(patch(active), """
				{"active":true}
				""").andExpect(status().isOk());
		assertThat(ids(income, false)).containsExactlyElementsOf(reversed);
		assertThat(ids(CATEGORIES, true)).containsExactlyElementsOf(expenses);
	}

	@Test
	void categoryOrderIsScopedToExpensesAndIncludesHiddenRows() throws Exception {
		var owner = users.findByEmail(INITIAL_EMAIL).orElseThrow();
		var income = new Category(owner, CategoryType.INCOME, "운동", "#123456", 500);
		entityManager.persist(income);
		long id = create(CATEGORIES, """
				{"name":"운동","color":"#12aBcD"}
				""");
		list(CATEGORIES, false).andExpect(jsonPath("$.length()").value(10))
				.andExpect(jsonPath("$[9].type").value("EXPENSE"))
				.andExpect(jsonPath("$[9].sortOrder").value(10));
		write(put(CATEGORIES + "/" + id), """
				{"name":"헬스","color":"#123ABC","sortOrder":25,"type":"EXPENSE"}
				""").andExpect(status().isOk()).andExpect(jsonPath("$.name").value("헬스"));
		changeActive(CATEGORIES, id, false);
		write(post(CATEGORIES), """
				{"name":"독서","color":"#345678"}
				""").andExpect(status().isCreated()).andExpect(jsonPath("$.sortOrder").value(26));
		list(CATEGORIES, true).andExpect(jsonPath("$.length()").value(11))
				.andExpect(jsonPath("$[9].name").value("헬스"))
				.andExpect(jsonPath("$[10].name").value("독서"));
		assertInaccessible(CATEGORIES, income.getId(), """
				{"name":"변경","color":"#456789","sortOrder":1}
				""");
	}

	@Test
	void categoryUpdateRequiresOrderAndAllowsKeepingTheSameName() throws Exception {
		String body = """
				{"name":"운동","color":"#112233"}
				""";
		long id = create(CATEGORIES, body);
		write(put(CATEGORIES + "/" + id), body).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("sortOrder"));
		write(put(CATEGORIES + "/" + id), """
				{"name":"운동","color":"#556677","sortOrder":2}
				""").andExpect(status().isOk()).andExpect(jsonPath("$.sortOrder").value(2));
	}

	@Test
	void hiddenCategoryStillReservesItsName() throws Exception {
		String body = """
				{"name":"운동","color":"#123456"}
				""";
		long id = create(CATEGORIES, body);
		changeActive(CATEGORIES, id, false);
		write(post(CATEGORIES), body).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("DUPLICATE_NAME"));
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void duplicateRenameIsRejectedAndOriginalNameIsPreserved() throws Exception {
		var response = list(CATEGORIES, false).andReturn().getResponse();
		long id = mapper.readTree(response.getContentAsByteArray()).get(0).get("id").asLong();
		write(put(CATEGORIES + "/" + id), """
				{"name":"카페","color":"#123456","sortOrder":1}
				""").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_NAME"));
		list(CATEGORIES, false).andExpect(jsonPath("$[0].name").value("식비"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			categories | {"name":"운동","color":"#123456"} | {"name":"수정","color":"#654321","sortOrder":1}
			payment-methods | {"name":"현금","type":"CASH"} | {"name":"수정"}
			persons | {"name":"동행"} | {"name":"수정"}
			""")
	void settingsCanBeHiddenEditedAndRestored(String resource, String body, String changed) throws Exception {
		String path = "/api/" + resource;
		long id = create(path, body);
		String match = "$[?(@.id == " + id + ")]";
		list(path, false).andExpect(jsonPath(match).isNotEmpty());
		write(patch(path + "/" + id + "/active"), "{}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("active"));
		changeActive(path, id, false);
		changeActive(path, id, false);
		list(path, false).andExpect(jsonPath(match).isEmpty());
		list(path, true).andExpect(jsonPath(match).isNotEmpty());
		write(put(path + "/" + id), changed).andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("수정")).andExpect(jsonPath("$.active").value(false));
		changeActive(path, id, true);
		entityManager.flush();
		entityManager.clear();
		list(path, false).andExpect(jsonPath(match + ".name").value("수정"));
	}

	@Test
	void sameNameIsAllowedForPersonsAndPaymentMethods() throws Exception {
		String person = "{\"name\":\"친구\"}";
		assertThat(create(PERSONS, person)).isNotEqualTo(create(PERSONS, person));
		String cash = "{\"name\":\"현금\",\"type\":\"CASH\"}";
		assertThat(create(METHODS, cash)).isNotEqualTo(create(METHODS, cash));
	}

	@Test
	void foreignSettingsAreAbsentAndCannotBeChanged() throws Exception {
		var other = users.save(new User("another@example.test", "test-hash", "다른 사용자", null));
		var category = new Category(other, CategoryType.EXPENSE, "식비", "#112233", 100);
		var method = new PaymentMethod(other, "현금", PaymentMethodType.CASH, null, null, null, null);
		var person = new Person(other, "다른 동행");
		entityManager.persist(category);
		entityManager.persist(method);
		entityManager.persist(person);
		entityManager.flush();
		entityManager.clear();

		assertInaccessible(CATEGORIES, category.getId(), """
				{"name":"변경","color":"#456789","sortOrder":1}
				""");
		for (String path : List.of(CATEGORIES + "/" + category.getId(), METHODS + "/" + method.getId(),
				PERSONS + "/" + person.getId())) {
			write(delete(path), "").andExpect(status().isNotFound());
		}
		assertInaccessible(METHODS, method.getId(), "{\"name\":\"변경\"}");
		assertInaccessible(PERSONS, person.getId(), "{\"name\":\"변경\"}");
		write(post(PERSONS), "{\"name\":\"동행\",\"userId\":" + other.getId() + "}")
				.andExpect(status().isCreated());
		list(PERSONS, false).andExpect(jsonPath("$[0].name").value("동행"));
	}

	@Test
	void creditUpdatePreservesTypeAndClearsOmittedOptionalValues() throws Exception {
		long id = create(METHODS, CREDIT);
		entityManager.flush();
		entityManager.clear();
		list(METHODS, false)
				.andExpect(jsonPath("$[2].closingDay").value(31))
				.andExpect(jsonPath("$[2].paymentDay").value(14))
				.andExpect(jsonPath("$[2].paymentMonthOffset").value(1))
				.andExpect(jsonPath("$[2].annualFee").value(15000))
				.andExpect(jsonPath("$[2].annualFeeMonth").value(2))
				.andExpect(jsonPath("$[2].annualFeeDay").value(29))
				.andExpect(jsonPath("$[2].performanceTarget").value(200000))
				.andExpect(jsonPath("$[2].performanceBenefit").value("할인"));
		write(put(METHODS + "/" + id), """
				{"name":"변경","closingDay":8,"paymentDay":22,"paymentMonthOffset":0}
				""").andExpect(status().isOk()).andExpect(jsonPath("$.type").value("CREDIT"));
		entityManager.flush();
		entityManager.clear();
		var saved = entityManager.find(PaymentMethod.class, id);
		assertThat(saved.getPaymentCycle().paymentDay()).isEqualTo(22);
		assertThat(saved.getAnnualFee()).isNull();
		assertThat(saved.getPerformanceTarget()).isNull();
		assertThat(saved.getPerformanceBenefit()).isNull();
	}

	@Test
	void paymentUpdateValidatesAgainstStoredTypeWhenOmitted() throws Exception {
		long id = create(METHODS, CREDIT);
		write(put(METHODS + "/" + id), "{\"name\":\"신용\"}")
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("closingDay"));
		write(put(METHODS + "/" + id), """
				{"name":"신용","closingDay":8,"paymentDay":7,"paymentMonthOffset":0}
				""").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("paymentDay"));
	}

	@Test
	void typeChangeIsRejectedWithoutMutatingThePaymentMethod() throws Exception {
		long id = create(METHODS, "{\"name\":\"체크\",\"type\":\"DEBIT\"}");
		write(put(METHODS + "/" + id), "{\"name\":\"변경\",\"type\":\"CASH\"}")
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("type"));
		entityManager.flush();
		entityManager.clear();
		var saved = entityManager.find(PaymentMethod.class, id);
		assertThat(saved.getType()).isEqualTo(PaymentMethodType.DEBIT);
		assertThat(saved.getName()).isEqualTo("체크");
	}

	@Test
	void debitAcceptsZeroTargetAndAnnualFee() throws Exception {
		write(post(METHODS), """
				{"name":"체크","type":"DEBIT","performanceTarget":0,"annualFee":0,"annualFeeMonth":3,"annualFeeDay":10}
				""").andExpect(status().isCreated())
				.andExpect(jsonPath("$.annualFee").value(0))
				.andExpect(jsonPath("$.performanceTarget").value(0));
	}

	@ParameterizedTest
	@ValueSource(strings = {"CREDIT", "DEBIT", "CASH", "TRANSFER"})
	void allTypesAllowBenefitTextWithoutTarget(String type) throws Exception {
		String body = type.equals("CREDIT") ? """
				{"name":"카드","type":"CREDIT","performanceBenefit":"혜택","closingDay":31,"paymentDay":14,"paymentMonthOffset":2}
				""" : """
				{"name":"결제","type":"%s","performanceBenefit":"혜택"}
				""".formatted(type);
		write(post(METHODS), body).andExpect(status().isCreated())
				.andExpect(jsonPath("$.performanceBenefit").value("혜택"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			categories | {"name":"식사","type":"UNKNOWN","color":"#123456"} | type
			categories | {"name":"운동","color":"#GGGGGG"} | color
			categories | {"name":"운동","color":"#123456","sortOrder":1.5} | sortOrder
			persons | {"name":" "} | name
			payment-methods | {"name":"카드"} | type
			payment-methods | {"name":"카드","type":1} | type
			payment-methods | {"name":"카드","type":"CREDIT"} | closingDay
			payment-methods | {"name":"카드","type":"CREDIT","closingDay":31,"paymentDay":14} | paymentMonthOffset
			payment-methods | {"name":"카드","type":"CREDIT","closingDay":0,"paymentDay":14,"paymentMonthOffset":1} | closingDay
			payment-methods | {"name":"카드","type":"CREDIT","closingDay":8,"paymentDay":32,"paymentMonthOffset":1} | paymentDay
			payment-methods | {"name":"카드","type":"CREDIT","closingDay":8,"paymentDay":8,"paymentMonthOffset":0} | paymentDay
			payment-methods | {"name":"카드","type":"CREDIT","closingDay":8,"paymentDay":14,"paymentMonthOffset":3} | paymentMonthOffset
			payment-methods | {"name":"체크","type":"DEBIT","closingDay":8,"paymentDay":14,"paymentMonthOffset":0} | closingDay
			payment-methods | {"name":"체크","type":"DEBIT","performanceTarget":-1} | performanceTarget
			payment-methods | {"name":"체크","type":"DEBIT","performanceTarget":1.5} | performanceTarget
			payment-methods | {"name":"체크","type":"DEBIT","annualFee":0,"annualFeeMonth":1} | annualFeeDay
			payment-methods | {"name":"체크","type":"DEBIT","annualFeeMonth":1,"annualFeeDay":14} | annualFee
			payment-methods | {"name":"체크","type":"DEBIT","annualFee":0,"annualFeeMonth":13,"annualFeeDay":14} | annualFeeMonth
			payment-methods | {"name":"체크","type":"DEBIT","annualFee":-1,"annualFeeMonth":1,"annualFeeDay":14} | annualFee
			payment-methods | {"name":"현금","type":"CASH","performanceTarget":0} | performanceTarget
			payment-methods | {"name":"이체","type":"TRANSFER","annualFee":0,"annualFeeMonth":1,"annualFeeDay":14} | annualFee
			""")
	void rejectsInvalidSettingsWithFieldErrors(String resource, String json, String field) throws Exception {
		write(post("/api/" + resource), json)
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors[0].field").value(field));
	}

	@Test
	void hidingSettingsPreservesExpenseLinksAndOriginalDueDate() throws Exception {
		var owner = users.findByEmail(INITIAL_EMAIL).orElseThrow();
		long categoryId = create(CATEGORIES, "{\"name\":\"취미\",\"color\":\"#123456\"}");
		long paymentId = create(METHODS, CREDIT);
		long personId = create(PERSONS, "{\"name\":\"친구\"}");
		var expense = new Expense(owner, entityManager.find(Category.class, categoryId),
				entityManager.find(PaymentMethod.class, paymentId), "영화", 15000, LocalDate.of(2026, 12, 10), 1, false, null);
		var companion = new ExpensePerson(expense, entityManager.find(Person.class, personId));
		var payment = new CardPayment(expense, 1, 15000, LocalDate.of(2027, 1, 14));
		entityManager.persist(expense);
		entityManager.persist(companion);
		entityManager.persist(payment);
		write(put(METHODS + "/" + paymentId), """
				{"name":"신용","closingDay":31,"paymentDay":20,"paymentMonthOffset":1}
				""").andExpect(status().isOk());
		changeActive(CATEGORIES, categoryId, false);
		changeActive(METHODS, paymentId, false);
		changeActive(PERSONS, personId, false);
		entityManager.flush();
		entityManager.clear();

		var saved = entityManager.find(Expense.class, expense.getId());
		var linkedPerson = entityManager.find(ExpensePerson.class, companion.getId()).getPerson();
		assertThat(saved.getCategory().getName()).isEqualTo("취미");
		assertThat(saved.getPaymentMethod().getPaymentCycle().paymentDay()).isEqualTo(20);
		assertThat(linkedPerson.getName()).isEqualTo("친구");
		assertThat(entityManager.find(CardPayment.class, payment.getId()).getDueDate()).isEqualTo(LocalDate.of(2027, 1, 14));
		assertThatThrownBy(() -> saved.getCategory().requireForNewExpense(owner)).isInstanceOf(BusinessException.class);
		assertThatThrownBy(() -> saved.getPaymentMethod().requireForNewExpense(owner)).isInstanceOf(BusinessException.class);
		assertThatThrownBy(() -> linkedPerson.requireForNewExpense(owner)).isInstanceOf(BusinessException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = {"EXPENSE", "INCOME"})
	void unusedCategoryCanBeDeletedAndItsNameReused(String type) throws Exception {
		String body = """
				{"name":"운동","type":"%s","color":"#123456"}
				""".formatted(type);
		long id = create(CATEGORIES, body);
		String path = CATEGORIES + "/" + id + "?type=" + type;
		mvc.perform(delete(path).cookie(session)).andExpect(status().isForbidden());
		String otherType = type.equals("INCOME") ? "EXPENSE" : "INCOME";
		write(delete(CATEGORIES + "/" + id + "?type=" + otherType), "").andExpect(status().isNotFound());
		write(delete(path), "").andExpect(status().isNoContent());
		entityManager.flush();
		entityManager.clear();
		assertThat(ids(CATEGORIES + "?type=" + type, true)).doesNotContain(id);
		write(delete(path), "").andExpect(status().isNotFound());
		create(CATEGORIES, body);
	}

	@ParameterizedTest
	@ValueSource(strings = {"EXPENSE", "INCOME"})
	void usedCategoryCanOnlyBeHiddenUntilItsEntryIsGone(String type) throws Exception {
		var owner = users.findByEmail(INITIAL_EMAIL).orElseThrow();
		long id = create(CATEGORIES, """
				{"name":"취미","type":"%s","color":"#123456"}
				""".formatted(type));
		var category = entityManager.find(Category.class, id);
		var date = LocalDate.of(2026, 12, 10);
		Object entry = type.equals("INCOME") ? new Income(owner, category, null, "중고 판매", 15000, date, null)
				: new Expense(owner, category, null, "영화", 15000, date, 1, false, null);
		entityManager.persist(entry);
		String path = CATEGORIES + "/" + id + "?type=" + type;
		write(delete(path), "").andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SETTING_IN_USE"));
		write(patch(CATEGORIES + "/" + id + "/active?type=" + type), "{\"active\":false}").andExpect(status().isOk());
		write(delete(path), "").andExpect(status().isConflict());
		assertThat(ids(CATEGORIES + "?type=" + type, true)).contains(id);
		entityManager.remove(entry);
		write(delete(path), "").andExpect(status().isNoContent());
	}

	@ParameterizedTest
	@ValueSource(strings = {METHODS, PERSONS})
	void unusedMethodOrPersonCanBeDeleted(String resource) throws Exception {
		long id = create(resource, resource.equals(METHODS) ? CREDIT : "{\"name\":\"친구\"}");
		String path = resource + "/" + id;
		mvc.perform(delete(path).cookie(session)).andExpect(status().isForbidden());
		write(delete(path), "").andExpect(status().isNoContent());
		entityManager.flush();
		entityManager.clear();
		assertThat(ids(resource, true)).doesNotContain(id);
		write(delete(path), "").andExpect(status().isNotFound());
	}

	@ParameterizedTest
	@ValueSource(strings = {"expense", "income", "person"})
	void usedMethodOrPersonCanOnlyBeHiddenUntilTheLinkIsGone(String usage) throws Exception {
		var owner = users.findByEmail(INITIAL_EMAIL).orElseThrow();
		String resource = usage.equals("person") ? PERSONS : METHODS;
		long id = create(resource, usage.equals("person") ? "{\"name\":\"친구\"}" : "{\"name\":\"통장\",\"type\":\"TRANSFER\"}");
		var category = entityManager.find(Category.class,
				ids(usage.equals("income") ? CATEGORIES + "?type=INCOME" : CATEGORIES, false).getFirst());
		var method = usage.equals("person") ? null : entityManager.find(PaymentMethod.class, id);
		var date = LocalDate.of(2026, 12, 10);
		Object link = usage.equals("income") ? new Income(owner, category, method, "급여", 15000, date, null)
				: new Expense(owner, category, method, "영화", 15000, date, 1, false, null);
		entityManager.persist(link);
		if (usage.equals("person")) {
			link = new ExpensePerson((Expense) link, entityManager.find(Person.class, id));
			entityManager.persist(link);
		}
		String path = resource + "/" + id;
		write(delete(path), "").andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SETTING_IN_USE"));
		changeActive(resource, id, false);
		write(delete(path), "").andExpect(status().isConflict());
		assertThat(ids(resource, true)).contains(id);
		entityManager.remove(link);
		write(delete(path), "").andExpect(status().isNoContent());
	}

	private void assertInaccessible(String path, long id, String update) throws Exception {
		list(path, true).andExpect(jsonPath("$[?(@.id == " + id + ")]").isEmpty());
		write(put(path + "/" + id), update)
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		write(patch(path + "/" + id + "/active"), "{\"active\":false}")
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	private ResultActions list(String path, boolean includeInactive) throws Exception {
		var request = get(path).cookie(session);
		if (includeInactive) {
			request.param("includeInactive", "true");
		}
		return mvc.perform(request).andExpect(status().isOk());
	}

	private List<Long> ids(String path, boolean includeInactive) throws Exception {
		var response = list(path, includeInactive).andReturn().getResponse();
		var result = new ArrayList<Long>();
		mapper.readTree(response.getContentAsByteArray()).forEach(item -> result.add(item.get("id").asLong()));
		return result;
	}

	private ResultActions reorder(String path, List<Long> ids) throws Exception {
		return write(patch(path + "/order"), mapper.writeValueAsString(Map.of("ids", ids)));
	}

	private long create(String path, String body) throws Exception {
		var response = write(post(path), body).andExpect(status().isCreated())
				.andExpect(jsonPath("$.active").value(true))
				.andExpect(jsonPath("$.user").doesNotHaveJsonPath())
				.andExpect(jsonPath("$.userId").doesNotHaveJsonPath())
				.andReturn().getResponse();
		return mapper.readTree(response.getContentAsByteArray()).get("id").asLong();
	}

	private void changeActive(String path, long id, boolean active) throws Exception {
		write(patch(path + "/" + id + "/active"), mapper.writeValueAsString(Map.of("active", active)))
				.andExpect(status().isOk()).andExpect(jsonPath("$.active").value(active));
	}

	private ResultActions write(MockHttpServletRequestBuilder request, String body) throws Exception {
		return mvc.perform(request.cookie(session, csrf).header("X-XSRF-TOKEN", csrf.getValue())
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}
}
