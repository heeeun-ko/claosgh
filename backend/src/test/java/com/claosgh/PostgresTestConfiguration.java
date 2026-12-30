package com.claosgh;

import java.util.UUID;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

	public static final String INITIAL_EMAIL = "initial@example.test";
	public static final String INITIAL_PASSWORD = UUID.randomUUID().toString();
	public static final String INITIAL_NAME = "테스트 사용자";

	@Bean
	DynamicPropertyRegistrar initialAccount() {
		return registry -> {
			registry.add("INITIAL_USER_EMAIL", () -> INITIAL_EMAIL);
			registry.add("INITIAL_USER_PASSWORD", () -> INITIAL_PASSWORD);
			registry.add("INITIAL_USER_NAME", () -> INITIAL_NAME);
		};
	}

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgres(Environment environment) {
		var postgres = new PostgreSQLContainer("postgres:17-alpine");
		if (environment.matchesProfiles("prod")) {
			// 운영 환경처럼 Spring이 기동하기 전에 빈 DB에 스키마를 적용한다.
			postgres.withCopyToContainer(MountableFile.forClasspathResource("db/schema.sql"),
					"/docker-entrypoint-initdb.d/schema.sql");
		}
		return postgres;
	}
}
