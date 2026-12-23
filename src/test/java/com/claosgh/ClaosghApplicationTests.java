package com.claosgh;

import java.time.Clock;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class ClaosghApplicationTests {

	@Autowired
	private Clock clock;

	@Autowired
	private JdbcClient jdbc;

	@Test
	void contextLoads() {
		assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Seoul"));
	}

	@Test
	void initializesSessionTablesInPostgres() {
		var tables = jdbc.sql("""
				select table_name from information_schema.tables
				where table_schema = current_schema()
				and table_name in ('spring_session', 'spring_session_attributes')
				""").query(String.class).list();

		assertThat(tables).containsExactlyInAnyOrder("spring_session", "spring_session_attributes");
	}

}
