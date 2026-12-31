package com.claosgh.auth;

import com.claosgh.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static com.claosgh.PostgresTestConfiguration.INITIAL_NAME;
import static com.claosgh.PostgresTestConfiguration.INITIAL_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class InitialAccountIntegrationTest {

	@Autowired
	private InitialAccountInitializer initializer;
	@Autowired
	private JdbcClient jdbc;
	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void repeatedInitializationPreservesTheFirstAccountAndItsDefaults() {
		String hash = jdbc.sql("select password from users").query(String.class).single();
		assertThat(passwordEncoder.matches(INITIAL_PASSWORD, hash)).isTrue();

		initializer.run(new DefaultApplicationArguments());

		assertThat(jdbc.sql("select count(*) from users").query(Long.class).single()).isOne();
		long userId = jdbc.sql("select id from users where email = ? and name = ? and password = ?")
				.params(INITIAL_EMAIL, INITIAL_NAME, hash).query(Long.class).single();

		var categories = jdbc.sql("""
				select name, color, sort_order from category
				where user_id = ? and type = 'EXPENSE' and active order by sort_order
				""").param(userId).query(InitialCategory.class).list();
		assertThat(categories).extracting(InitialCategory::name)
				.containsExactly("식비", "카페", "교통", "쇼핑", "생활", "의료", "문화", "경조사", "기타");
		assertThat(categories).extracting(InitialCategory::sortOrder).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9);
		assertThat(categories).extracting(InitialCategory::color).doesNotHaveDuplicates();
		assertThat(categories.get(3).color()).isEqualTo("#F59E0B");
		assertThat(jdbc.sql("select count(*) from category where type = 'EXPENSE'").query(Long.class).single()).isEqualTo(9);
		assertIncomeDefaults(userId);

		var methods = jdbc.sql("select type || '/' || name from payment_method where user_id = ? and active")
				.param(userId).query(String.class).list();
		assertThat(methods).containsExactlyInAnyOrder("CASH/현금", "TRANSFER/계좌이체");
		assertThat(jdbc.sql("select count(*) from payment_method").query(Long.class).single()).isEqualTo(2);
	}

	@Test
	@Transactional
	void addsIncomeDefaultsToExistingAccountsOnlyOnceAndKeepsHiddenAndRenamedCategories() {
		long existing = jdbc.sql("""
				insert into users (created_at, updated_at, email, name, password)
				values (now(), now(), 'legacy@example.test', '기존 사용자', 'legacy-hash') returning id
				""").query(Long.class).single();
		initializer.run(new DefaultApplicationArguments());
		assertIncomeDefaults(existing);
		jdbc.sql("update category set active=false where user_id=? and type='INCOME'").param(existing).update();
		jdbc.sql("update category set name='급여' where user_id=? and name='월급'").param(existing).update();
		initializer.run(new DefaultApplicationArguments());
		assertThat(jdbc.sql("select name from category where user_id=? and not active order by sort_order")
				.param(existing).query(String.class).list()).containsExactly("급여", "상여금", "부수입", "이자", "용돈", "기타");
		assertThat(jdbc.sql("select count(*) from category where user_id=?").param(existing)
				.query(Long.class).single()).isEqualTo(6);
	}

	private void assertIncomeDefaults(long userId) {
		var income = jdbc.sql("""
				select name, color, sort_order from category
				where user_id = ? and type = 'INCOME' and active order by sort_order
				""").param(userId).query(InitialCategory.class).list();
		assertThat(income).extracting(InitialCategory::name)
				.containsExactly("월급", "상여금", "부수입", "이자", "용돈", "기타");
		assertThat(income).extracting(InitialCategory::sortOrder).containsExactly(1, 2, 3, 4, 5, 6);
		assertThat(income).extracting(InitialCategory::color).doesNotHaveDuplicates();
	}

	private record InitialCategory(String name, String color, int sortOrder) {
	}
}
