package com.claosgh;

import java.util.UUID;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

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
	PostgreSQLContainer postgres() {
		return new PostgreSQLContainer("postgres:17-alpine");
	}
}
