package com.claosgh;

import java.time.LocalDate;

import com.claosgh.cardpayment.CardPayment;
import com.claosgh.cardpayment.CardPaymentRepository;
import com.claosgh.category.Category;
import com.claosgh.category.CategoryRepository;
import com.claosgh.category.CategoryType;
import com.claosgh.expense.Expense;
import com.claosgh.expense.ExpensePerson;
import com.claosgh.expense.ExpensePersonRepository;
import com.claosgh.expense.ExpenseRepository;
import com.claosgh.global.BaseEntity;
import com.claosgh.paymentmethod.AnnualFee;
import com.claosgh.paymentmethod.PaymentCycle;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.paymentmethod.PaymentMethodRepository;
import com.claosgh.paymentmethod.PaymentMethodType;
import com.claosgh.person.Person;
import com.claosgh.person.PersonRepository;
import com.claosgh.user.User;
import com.claosgh.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@Transactional
class EntityPersistenceTest {

	private static final LocalDate USED_DATE = LocalDate.of(2026, 12, 20);
	private static final LocalDate DUE_DATE = LocalDate.of(2027, 1, 14);

	@Autowired
	private EntityManager entityManager;
	@Autowired
	private JdbcClient jdbc;
	@Autowired
	private UserRepository users;
	@Autowired
	private CategoryRepository categories;
	@Autowired
	private PaymentMethodRepository methods;
	@Autowired
	private PersonRepository persons;
	@Autowired
	private ExpenseRepository expenses;
	@Autowired
	private ExpensePersonRepository companions;
	@Autowired
	private CardPaymentRepository payments;

	private User owner;
	private Category category;
	private PaymentMethod card;
	private Person person;
	private Expense expense;

	@BeforeEach
	void setUp() {
		owner = users.save(new User("owner@example.com", "test-hash", "사용자", LocalDate.of(2000, 2, 29)));
		category = categories.save(new Category(owner, CategoryType.EXPENSE, "쇼핑", "#F59E0B", 4));
		card = methods.save(new PaymentMethod(owner, "카드", PaymentMethodType.CREDIT,
				new PaymentCycle(31, 14, 1), 200_000L, "커피 할인", new AnnualFee(15_000, 2, 29)));
		person = persons.save(new Person(owner, "친구"));
		expense = expenses.save(new Expense(owner, category, card, "노트북", 1_200_000, USED_DATE, 3, false, null));
	}

	@Test
	void reloadsAllSevenEntitiesAndAuditFieldsFromPostgres() {
		var companion = companions.save(new ExpensePerson(expense, person));
		var payment = payments.save(new CardPayment(expense, 1, 400_000, DUE_DATE));
		entityManager.flush();
		entityManager.clear();

		Long userId = owner.getId();
		var savedExpense = expenses.findByIdAndUser_Id(expense.getId(), userId).orElseThrow();
		var persistence = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();
		assertThat(persistence.isLoaded(savedExpense, "category")).isFalse();
		assertThat(persistence.isLoaded(savedExpense, "paymentMethod")).isFalse();
		var savedOwner = users.findById(userId).orElseThrow();
		var savedCategory = categories.findByIdAndUser_Id(category.getId(), userId).orElseThrow();
		var savedCard = methods.findByIdAndUser_Id(card.getId(), userId).orElseThrow();
		var savedPerson = persons.findByIdAndUser_Id(person.getId(), userId).orElseThrow();
		var savedCompanion = companions.findByIdAndExpense_User_Id(companion.getId(), userId).orElseThrow();
		var savedPayment = payments.findByIdAndExpense_User_Id(payment.getId(), userId).orElseThrow();

		assertThat(new BaseEntity[]{savedOwner, savedCategory, savedCard, savedExpense, savedPerson,
				savedCompanion, savedPayment}).allSatisfy(entity -> {
			assertThat(entity.getId()).isPositive();
			assertThat(entity.getCreatedAt()).isNotNull();
			assertThat(entity.getUpdatedAt()).isNotNull();
		});
		assertThat(savedOwner.getBirthday()).isEqualTo(LocalDate.of(2000, 2, 29));
		assertThat(savedCategory.getType()).isEqualTo(CategoryType.EXPENSE);
		assertThat(savedCategory.isActive()).isTrue();
		assertThat(savedCard.getType()).isEqualTo(PaymentMethodType.CREDIT);
		assertThat(savedCard.getPaymentCycle()).isEqualTo(card.getPaymentCycle());
		assertThat(savedCard.getAnnualFee()).isEqualTo(card.getAnnualFee());
		assertThat(savedCard.isActive()).isTrue();
		assertThat(savedPerson.isActive()).isTrue();
		assertThat(savedExpense.getAmount()).isEqualTo(1_200_000);
		assertThat(savedExpense.getMyAmount()).isEqualTo(savedExpense.getAmount());
		assertThat(savedExpense.getUsedDate()).isEqualTo(USED_DATE);
		assertThat(savedExpense.getCategory().getId()).isEqualTo(category.getId());
		assertThat(savedExpense.getPaymentMethod().getId()).isEqualTo(card.getId());
		assertThat(savedCompanion.getPerson().getId()).isEqualTo(person.getId());
		assertThat(savedCompanion.getReceivableAmount()).isZero();
		assertThat(savedCompanion.getReceivedDate()).isNull();
		assertThat(savedPayment.getExpense().getId()).isEqualTo(expense.getId());
		assertThat(savedPayment.getAmount()).isEqualTo(400_000);
		assertThat(savedPayment.getDueDate()).isEqualTo(DUE_DATE);
	}

	@Test
	void optionalColumnsStayNullAndAmountsUseBigint() {
		var cash = methods.save(new PaymentMethod(owner, "현금", PaymentMethodType.CASH, null, null, null, null));
		var purchase = expenses.save(new Expense(owner, category, null, "구매", 3_000_000_000L, USED_DATE, 1, false, null));
		entityManager.flush();
		entityManager.clear();

		var savedCash = methods.findByIdAndUser_Id(cash.getId(), owner.getId()).orElseThrow();
		assertThat(savedCash.getPaymentCycle()).isNull();
		assertThat(savedCash.getAnnualFee()).isNull();
		var savedPurchase = expenses.findByIdAndUser_Id(purchase.getId(), owner.getId()).orElseThrow();
		assertThat(savedPurchase.getPaymentMethod()).isNull();
		assertThat(savedPurchase.getMyAmount()).isEqualTo(3_000_000_000L);
	}

	@Test
	void zeroTargetsAndFeesAreDistinctFromMissingValues() {
		var debit = methods.save(new PaymentMethod(owner, "체크", PaymentMethodType.DEBIT,
				null, 0L, null, new AnnualFee(0, 3, 10)));
		entityManager.flush();
		entityManager.clear();

		var saved = methods.findByIdAndUser_Id(debit.getId(), owner.getId()).orElseThrow();
		assertThat(saved.getPerformanceTarget()).isZero();
		assertThat(saved.getAnnualFee()).isEqualTo(new AnnualFee(0, 3, 10));
		assertThat(saved.getPaymentCycle()).isNull();
	}

	@ParameterizedTest
	@CsvSource({"CASH", "TRANSFER", "DEBIT", "CREDIT"})
	void benefitsAreIndependentOfTypeAndTarget(PaymentMethodType type) {
		var cycle = type == PaymentMethodType.CREDIT ? new PaymentCycle(8, 22, 0) : null;
		var method = methods.save(new PaymentMethod(owner, "결제", type, cycle, null, "혜택 메모", null));
		entityManager.flush();
		entityManager.clear();

		var saved = methods.findByIdAndUser_Id(method.getId(), owner.getId()).orElseThrow();
		assertThat(saved.getPerformanceBenefit()).isEqualTo("혜택 메모");
		assertThat(saved.getPerformanceTarget()).isNull();
	}

	@Test
	void queriesAreScopedToTheOwnerIncludingIndirectAssociations() {
		Long otherId = users.save(new User("other@example.com", "test-hash", "다른 사용자", null)).getId();
		var companion = companions.save(new ExpensePerson(expense, person));
		var payment = payments.save(new CardPayment(expense, 1, 400_000, DUE_DATE));

		assertThat(categories.findByIdAndUser_Id(category.getId(), otherId)).isEmpty();
		assertThat(methods.findByIdAndUser_Id(card.getId(), otherId)).isEmpty();
		assertThat(persons.findByIdAndUser_Id(person.getId(), otherId)).isEmpty();
		assertThat(expenses.findByIdAndUser_Id(expense.getId(), otherId)).isEmpty();
		assertThat(companions.findByIdAndExpense_User_Id(companion.getId(), otherId)).isEmpty();
		assertThat(payments.findByIdAndExpense_User_Id(payment.getId(), otherId)).isEmpty();
	}

	@Test
	void rejectsDuplicateEmail() {
		assertThatThrownBy(() -> users.save(new User(owner.getEmail(), "test-hash", "중복", null)))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("uk_users_email");
	}

	@Test
	void categoryNameIsUniqueWithinUserAndType() {
		var other = users.save(new User("other@example.com", "test-hash", "다른 사용자", null));
		categories.save(new Category(other, CategoryType.EXPENSE, "쇼핑", "#000000", 1));
		categories.save(new Category(owner, CategoryType.INCOME, "쇼핑", "#000000", 1));
		assertThatThrownBy(() -> categories.save(new Category(owner, CategoryType.EXPENSE, "쇼핑", "#000000", 2)))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("uk_category_user_type_name");
	}

	@Test
	void rejectsDuplicateInstallmentNumberWithinExpense() {
		payments.save(new CardPayment(expense, 1, 400_000, DUE_DATE));
		payments.save(new CardPayment(expense, 2, 400_000, DUE_DATE.plusMonths(1)));
		assertThatThrownBy(() -> payments.save(new CardPayment(expense, 1, 410_000, DUE_DATE)))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("uk_card_payment_expense_installment");
	}

	@Test
	void rejectsDuplicateCompanionWithinExpense() {
		companions.save(new ExpensePerson(expense, person));
		assertThatThrownBy(() -> companions.save(new ExpensePerson(expense, person)))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("uk_expense_person_expense_person");
	}

	@Test
	void createsNamedForeignKeysAndIndexes() {
		var keys = jdbc.sql("""
				select constraint_name from information_schema.table_constraints
				where table_schema = current_schema() and constraint_type = 'FOREIGN KEY'
				""").query(String.class).list();
		assertThat(keys).contains("fk_category_user", "fk_person_user", "fk_payment_method_user",
				"fk_expense_user", "fk_expense_category", "fk_expense_payment_method",
				"fk_expense_person_expense", "fk_expense_person_person", "fk_card_payment_expense");

		var indexes = jdbc.sql("""
				select indexname || ':' || tablename || ':' || substring(indexdef from '\\(.*\\)$')
				from pg_indexes where schemaname = current_schema()
				""").query(String.class).list();
		assertThat(indexes).contains(
				"idx_expense_user_used_date:expense:(user_id, used_date)",
				"idx_expense_payment_method_used_date:expense:(payment_method_id, used_date)",
				"idx_card_payment_due_date:card_payment:(due_date)");
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"update payment_method set annual_fee_day = null | ck_payment_method_annual_fee",
			"update payment_method set annual_fee = -1 | ck_payment_method_annual_fee",
			"update payment_method set performance_target = -1 | ck_payment_method_performance",
			"update payment_method set payment_month_offset = 0 | ck_payment_method_cycle",
			"update payment_method set closing_day = null | ck_payment_method_cycle",
			"update expense set amount = 2, my_amount = 2 | ck_expense_amount",
			"update expense set installment_months = 37 | ck_expense_installment_months",
			"update category set color = '#ZZZZZZ' | ck_category_color"
	})
	void checksValuesEvenForDirectSql(String sql, String constraint) {
		assertThatThrownBy(() -> jdbc.sql(sql).update())
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining(constraint);
	}

	@Test
	void deletingExpenseCascadesOnlyToPaymentsAndCompanions() {
		companions.save(new ExpensePerson(expense, person));
		payments.save(new CardPayment(expense, 1, 400_000, DUE_DATE));
		entityManager.remove(expense);
		entityManager.flush();
		entityManager.clear();

		assertThat(jdbc.sql("select count(*) from expense_person").query(Long.class).single()).isZero();
		assertThat(jdbc.sql("select count(*) from card_payment").query(Long.class).single()).isZero();
		assertThat(persons.findByIdAndUser_Id(person.getId(), owner.getId())).isPresent();
		assertThat(methods.findByIdAndUser_Id(card.getId(), owner.getId())).isPresent();
	}
}
