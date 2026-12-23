package com.claosgh;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.cardpayment.CardPayment;
import com.claosgh.cardpayment.CardPaymentService;
import com.claosgh.category.Category;
import com.claosgh.category.CategoryType;
import com.claosgh.expense.Expense;
import com.claosgh.paymentmethod.AnnualFee;
import com.claosgh.paymentmethod.PaymentCycle;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.paymentmethod.PaymentMethodType;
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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static com.claosgh.PostgresTestConfiguration.INITIAL_PASSWORD;
import static com.claosgh.paymentmethod.PaymentMethodType.CASH;
import static com.claosgh.paymentmethod.PaymentMethodType.CREDIT;
import static com.claosgh.paymentmethod.PaymentMethodType.DEBIT;
import static com.claosgh.paymentmethod.PaymentMethodType.TRANSFER;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({PostgresTestConfiguration.class, CalendarAndCardIntegrationTest.FixedTime.class})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
class CalendarAndCardIntegrationTest {

	private static final String CALENDAR = "/api/calendar";
	private static final String SUMMARY = "/api/cards/summary";
	private static final PaymentCycle CYCLE = new PaymentCycle(31, 14, 1);

	@TestConfiguration(proxyBeanMethods = false)
	static class FixedTime {
		@Bean
		@Primary
		Clock fixedClock() {
			return Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneId.of("Asia/Seoul"));
		}
	}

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
	@Autowired
	private CardPaymentService payments;

	private Cookie session;
	private Cookie csrf;
	private User owner;
	private Category category;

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
		category = save(new Category(owner, CategoryType.EXPENSE, "테스트", "#123456", 10));
	}

	@Test
	void countsInstallmentPurchaseOnceAndShowsEachSavedPaymentInItsDueMonth() throws Exception {
		var credit = method(CREDIT, 200_000L, new AnnualFee(15_000, 3, 10));
		spend(credit, "2026-12-20", 1_200_000, 3, false);

		calendar("2026-12").andExpect(jsonPath("$.month").value("2026-12"))
				.andExpect(jsonPath("$.totalSpent").value(1_200_000))
				.andExpect(jsonPath("$.days[0].date").value("2026-12-20"))
				.andExpect(jsonPath("$.days[0].spent").value(1_200_000))
				.andExpect(jsonPath("$.days[0].count").value(1))
				.andExpect(jsonPath("$.cardPayments").isEmpty());
		summary("2026-12").andExpect(jsonPath("$.month").value("2026-12"))
				.andExpect(jsonPath("$.totalDueThisMonth").value(0))
				.andExpect(jsonPath("$.totalDueNextMonth").value(400_000))
				.andExpect(jsonPath("$.cards[0].performance.used").value(1_200_000))
				.andExpect(jsonPath("$.cards[0].performance.remaining").value(0))
				.andExpect(jsonPath("$.cards[0].performance.achieved").value(true))
				.andExpect(jsonPath("$.cards[0].performance.rate").value(100))
				.andExpect(jsonPath("$.cards[0].dueThisMonth").value(nullValue()))
				.andExpect(jsonPath("$.cards[0].dueNextMonth.dueDate").value("2027-01-14"))
				.andExpect(jsonPath("$.cards[0].annualFee.nextDate").value("2027-03-10"))
				.andExpect(jsonPath("$.cards[0].annualFee.daysLeft").value(77));
		calendar("2027-01").andExpect(jsonPath("$.totalSpent").value(0))
				.andExpect(jsonPath("$.days").isEmpty())
				.andExpect(jsonPath("$.cardPayments[0].paymentMethodId").value(credit.getId()))
				.andExpect(jsonPath("$.cardPayments[0].amount").value(400_000))
				.andExpect(jsonPath("$.cardPayments[0].dueDate").value("2027-01-14"));
		summary("2027-01").andExpect(jsonPath("$.cards[0].performance.used").value(0))
				.andExpect(jsonPath("$.totalDueThisMonth").value(400_000))
				.andExpect(jsonPath("$.totalDueNextMonth").value(400_000));
	}

	@Test
	void excludedExpenseStillAppearsInSpendingAndUpcomingPayments() throws Exception {
		var credit = method(CREDIT, 120_000L, null);
		spend(credit, "2026-12-01", 40_000, 1, false);
		spend(credit, "2026-12-01", 12_000, 1, true);

		calendar("2026-12").andExpect(jsonPath("$.totalSpent").value(52_000))
				.andExpect(jsonPath("$.days.length()").value(1))
				.andExpect(jsonPath("$.days[0].spent").value(52_000))
				.andExpect(jsonPath("$.days[0].count").value(2));
		summary("2026-12").andExpect(jsonPath("$.cards[0].performance.used").value(40_000))
				.andExpect(jsonPath("$.cards[0].performance.remaining").value(80_000))
				.andExpect(jsonPath("$.cards[0].performance.rate").value(33))
				.andExpect(jsonPath("$.cards[0].performance.achieved").value(false))
				.andExpect(jsonPath("$.totalDueNextMonth").value(52_000));
	}

	@Test
	void debitContributesToPerformanceOnlyAndCalendarIncludesAllMethods() throws Exception {
		var debit = method(DEBIT, 0L, null);
		spend(debit, "2026-12-31", 30_000, 1, false);
		spend(method(CASH, null, null), "2026-12-01", 1_000, 1, false);
		spend(method(TRANSFER, null, null), "2026-12-01", 2_000, 1, false);
		spend(null, "2026-12-02", 3_000, 1, false);

		calendar("2026-12").andExpect(jsonPath("$.totalSpent").value(36_000))
				.andExpect(jsonPath("$.days.length()").value(3))
				.andExpect(jsonPath("$.days[0].date").value("2026-12-01"))
				.andExpect(jsonPath("$.days[2].date").value("2026-12-31"))
				.andExpect(jsonPath("$.cardPayments").isEmpty());
		summary("2026-12").andExpect(jsonPath("$.cards.length()").value(1))
				.andExpect(jsonPath("$.cards[0].type").value("DEBIT"))
				.andExpect(jsonPath("$.cards[0].performance.used").value(30_000))
				.andExpect(jsonPath("$.cards[0].performance.target").value(0))
				.andExpect(jsonPath("$.cards[0].performance.rate").value(100))
				.andExpect(jsonPath("$.cards[0].dueThisMonth").value(nullValue()))
				.andExpect(jsonPath("$.cards[0].dueNextMonth").value(nullValue()))
				.andExpect(jsonPath("$.totalDueThisMonth").value(0))
				.andExpect(jsonPath("$.totalDueNextMonth").value(0));
	}

	@Test
	void performanceUsesCalendarMonthsEvenWhenClosingDayDiffers() throws Exception {
		var credit = save(new PaymentMethod(owner, "카드", CREDIT, new PaymentCycle(8, 22, 0), 50_000L, null, null));
		spend(credit, "2026-11-30", 10_000, 1, false);
		spend(credit, "2026-12-01", 20_000, 1, false);
		summary("2026-11").andExpect(jsonPath("$.cards[0].performance.used").value(10_000))
				.andExpect(jsonPath("$.cards[0].dueNextMonth.amount").value(30_000));
		summary("2026-12").andExpect(jsonPath("$.cards[0].performance.used").value(20_000))
				.andExpect(jsonPath("$.cards[0].dueThisMonth.dueDate").value("2026-12-22"));
	}

	@Test
	void keepsUsageAndBenefitWhenTargetIsAbsent() throws Exception {
		var debit = method(DEBIT, null, null);
		spend(debit, "2026-12-01", 12_345, 1, false);
		summary("2026-12").andExpect(jsonPath("$.cards[0].performance.used").value(12_345))
				.andExpect(jsonPath("$.cards[0].performance.benefit").value("커피 할인"))
				.andExpect(jsonPath("$.cards[0].performance.target").value(nullValue()))
				.andExpect(jsonPath("$.cards[0].performance.remaining").value(nullValue()))
				.andExpect(jsonPath("$.cards[0].performance.achieved").value(nullValue()))
				.andExpect(jsonPath("$.cards[0].performance.rate").value(nullValue()))
				.andExpect(jsonPath("$.cards[0].annualFee").value(nullValue()));
	}

	@Test
	void usesMyShareForSpendingAndFullAmountForPerformance() throws Exception {
		var expense = spend(method(CREDIT, null, null), "2026-12-01", 40_000, 1, false);
		em.flush();
		jdbc.sql("update expense set my_amount = 10000 where id = ? and user_id = ?")
				.params(expense.getId(), owner.getId()).update();
		em.clear();
		calendar("2026-12").andExpect(jsonPath("$.totalSpent").value(10_000))
				.andExpect(jsonPath("$.days[0].spent").value(10_000));
		summary("2026-12").andExpect(jsonPath("$.cards[0].performance.used").value(40_000))
				.andExpect(jsonPath("$.totalDueNextMonth").value(40_000));
	}

	@Test
	void groupsByCardAndDateAndUsesStoredAmountsAndEarliestDateForSummary() throws Exception {
		var first = method(CREDIT, null, null);
		var second = method(CREDIT, null, null);
		var earlier = spend(first, "2026-11-01", 12_000, 1, false);
		spend(first, "2026-11-02", 8_000, 1, false);
		first.revise("변경", CREDIT, new PaymentCycle(31, 22, 1), null, null, null);
		spend(first, "2026-11-03", 5_000, 1, false);
		spend(second, "2026-11-04", 9_000, 1, false);
		spend(second, "2026-12-05", 1_000, 1, false);
		var payment = em.createQuery("select p from CardPayment p where p.expense = :expense", CardPayment.class)
				.setParameter("expense", earlier).getSingleResult();
		payments.changeAmount(owner.getId(), payment.getId(), 13_000);

		calendar("2026-12").andExpect(jsonPath("$.totalSpent").value(1_000))
				.andExpect(jsonPath("$.cardPayments.length()").value(3))
				.andExpect(jsonPath("$.cardPayments[0].amount").value(21_000))
				.andExpect(jsonPath("$.cardPayments[0].dueDate").value("2026-12-14"))
				.andExpect(jsonPath("$.cardPayments[1].amount").value(9_000))
				.andExpect(jsonPath("$.cardPayments[2].amount").value(5_000))
				.andExpect(jsonPath("$.cardPayments[2].dueDate").value("2026-12-22"));
		summary("2026-12").andExpect(jsonPath("$.totalDueThisMonth").value(35_000))
				.andExpect(jsonPath("$.totalDueNextMonth").value(1_000))
				.andExpect(jsonPath("$.cards[0].dueThisMonth.amount").value(26_000))
				.andExpect(jsonPath("$.cards[0].dueThisMonth.dueDate").value("2026-12-14"))
				.andExpect(jsonPath("$.cards[1].dueThisMonth.amount").value(9_000));
		summary("2026-11").andExpect(jsonPath("$.cards[0].dueNextMonth.dueDate").value("2026-12-14"))
				.andExpect(jsonPath("$.cards[0].dueNextMonth.amount").value(26_000))
				.andExpect(jsonPath("$.cards[0].performance.used").value(25_000));
	}

	@Test
	void hiddenCardsAppearOnlyWhilePaymentsAreDueAndKeepTheirFeeOffTheCalendar() throws Exception {
		var card = method(CREDIT, null, new AnnualFee(15_000, 12, 23));
		spend(card, "2026-11-03", 15_000, 1, false);
		card.changeActive(false);
		method(DEBIT, null, new AnnualFee(10_000, 12, 20)).changeActive(false);

		summary("2026-11").andExpect(jsonPath("$.cards.length()").value(1))
				.andExpect(jsonPath("$.cards[0].dueNextMonth.amount").value(15_000));
		summary("2026-12").andExpect(jsonPath("$.cards.length()").value(1))
				.andExpect(jsonPath("$.cards[0].paymentMethodId").value(card.getId()))
				.andExpect(jsonPath("$.cards[0].annualFee.amount").value(15_000))
				.andExpect(jsonPath("$.cards[0].annualFee.daysLeft").value(0));
		calendar("2026-12").andExpect(jsonPath("$.cardPayments[0].amount").value(15_000))
				.andExpect(jsonPath("$.annualFees").isEmpty());
		summary("2027-01").andExpect(jsonPath("$.cards").isEmpty())
				.andExpect(jsonPath("$.totalDueThisMonth").value(0))
				.andExpect(jsonPath("$.totalDueNextMonth").value(0));
	}

	@Test
	void projectsBirthdayAndFeeToRequestedYearButCountsDownFromToday() throws Exception {
		var debit = method(DEBIT, 0L, new AnnualFee(5_000, 2, 29));
		jdbc.sql("update users set birthday = ? where id = ?").params(LocalDate.of(2000, 2, 29), owner.getId()).update();

		calendar("2027-02").andExpect(jsonPath("$.birthday").value("2027-02-28"))
				.andExpect(jsonPath("$.annualFees[0].paymentMethodId").value(debit.getId()))
				.andExpect(jsonPath("$.annualFees[0].name").value("DEBIT"))
				.andExpect(jsonPath("$.annualFees[0].amount").value(5_000))
				.andExpect(jsonPath("$.annualFees[0].dueDate").value("2027-02-28"))
				.andExpect(jsonPath("$.totalSpent").value(0)).andExpect(jsonPath("$.days").isEmpty());
		calendar("2028-02").andExpect(jsonPath("$.birthday").value("2028-02-29"))
				.andExpect(jsonPath("$.annualFees[0].dueDate").value("2028-02-29"));
		calendar("2027-03").andExpect(jsonPath("$.birthday").value(nullValue()))
				.andExpect(jsonPath("$.annualFees").isEmpty());
		summary("2028-02").andExpect(jsonPath("$.cards[0].annualFee.nextDate").value("2027-02-28"))
				.andExpect(jsonPath("$.cards[0].annualFee.daysLeft").value(67))
				.andExpect(jsonPath("$.cards[0].performance.used").value(0))
				.andExpect(jsonPath("$.cards[0].performance.remaining").value(0))
				.andExpect(jsonPath("$.cards[0].performance.achieved").value(true))
				.andExpect(jsonPath("$.cards[0].performance.rate").value(100));
	}

	@Test
	void excludesEveryOtherUsersRecordIncludingTheirBirthdayAndFees() throws Exception {
		var other = save(new User("other-summary@example.test", "hash", "다른 사용자", LocalDate.of(1990, 12, 2)));
		var otherCategory = save(new Category(other, CategoryType.EXPENSE, "식비", "#321456", 1));
		var otherCard = save(new PaymentMethod(other, "다른 카드", CREDIT, new PaymentCycle(8, 22, 0),
				10_000L, null, new AnnualFee(20_000, 12, 9)));
		var expense = save(new Expense(other, otherCategory, otherCard, "식사", 40_000,
				LocalDate.of(2026, 12, 1), 2, false, null));
		payments.createFor(expense);
		calendar("2026-12").andExpect(jsonPath("$.totalSpent").value(0))
				.andExpect(jsonPath("$.days").isEmpty()).andExpect(jsonPath("$.cardPayments").isEmpty())
				.andExpect(jsonPath("$.annualFees").isEmpty()).andExpect(jsonPath("$.birthday").value(nullValue()));
		summary("2026-12").andExpect(jsonPath("$.cards").isEmpty())
				.andExpect(jsonPath("$.totalDueThisMonth").value(0))
				.andExpect(jsonPath("$.totalDueNextMonth").value(0));
	}

	@ParameterizedTest
	@ValueSource(strings = {CALENDAR, SUMMARY})
	void requiresLoginAndAValidMonth(String path) throws Exception {
		mvc.perform(get(path).param("month", "2026-12")).andExpect(status().isUnauthorized());
		mvc.perform(get(path).cookie(session)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("month"));
		for (String month : new String[]{"2026-13", "2026-00", "2026-12-01", "2026-1", "invalid"}) {
			mvc.perform(get(path).cookie(session).param("month", month))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
					.andExpect(jsonPath("$.errors[0].field").value("month"));
		}
	}

	private PaymentMethod method(PaymentMethodType type, Long target, AnnualFee fee) {
		return save(new PaymentMethod(owner, type.name(), type, type == CREDIT ? CYCLE : null, target, "커피 할인", fee));
	}

	private Expense spend(PaymentMethod method, String date, long amount, int months, boolean excluded) {
		var expense = save(new Expense(owner, category, method, "구매", amount, LocalDate.parse(date), months, excluded, null));
		payments.createFor(expense);
		return expense;
	}

	private <T> T save(T entity) {
		em.persist(entity);
		return entity;
	}

	private ResultActions calendar(String month) throws Exception {
		return read(CALENDAR, month);
	}

	private ResultActions summary(String month) throws Exception {
		return read(SUMMARY, month);
	}

	private ResultActions read(String path, String month) throws Exception {
		em.flush();
		em.clear();
		return mvc.perform(get(path).cookie(session).param("month", month)).andExpect(status().isOk());
	}
}
