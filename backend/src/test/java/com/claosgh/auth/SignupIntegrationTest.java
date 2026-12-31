package com.claosgh.auth;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.Executors;

import com.claosgh.PostgresTestConfiguration;
import com.claosgh.auth.dto.LoginRequest;
import com.claosgh.auth.dto.SignupRequest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("prod")
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class SignupIntegrationTest {

	private static final String PASSWORD = UUID.randomUUID().toString();

	@Autowired private MockMvc mvc;
	@Autowired private ObjectMapper mapper;
	@Autowired private JdbcClient jdbc;
	@Autowired private PasswordEncoder encoder;

	@Test
	void createsIsolatedDefaultsAndAllowsSeparateLogin() throws Exception {
		var csrf = csrfCookie();
		var request = new SignupRequest("  New@example.test ", PASSWORD, " 새 사용자 ", LocalDate.of(2000, 2, 29));
		var result = mvc.perform(signup(request, csrf))
				.andExpect(status().isCreated())
				.andExpect(cookie().doesNotExist("SESSION"))
				.andExpect(jsonPath("$.email").value("New@example.test"))
				.andExpect(jsonPath("$.name").value("새 사용자"))
				.andExpect(jsonPath("$.birthday").value("2000-02-29"))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andReturn().getResponse();
		assertThat(request.toString()).doesNotContain(PASSWORD);
		long id = mapper.readTree(result.getContentAsByteArray()).path("id").asLong();
		var hash = jdbc.sql("select password from users where id = ?").param(id).query(String.class).single();
		assertThat(hash).isNotEqualTo(PASSWORD);
		assertThat(encoder.matches(PASSWORD, hash)).isTrue();

		var login = mvc.perform(post("/api/auth/login").cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(new LoginRequest(request.email(), PASSWORD))))
				.andExpect(status().isNoContent()).andReturn().getResponse();
		var session = login.getCookie("SESSION");
		mvc.perform(get("/api/auth/me").cookie(session))
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.birthday").value("2000-02-29"));
		mvc.perform(get("/api/categories").cookie(session))
				.andExpect(jsonPath("$.length()").value(9))
				.andExpect(jsonPath("$[3].name").value("쇼핑"));
		mvc.perform(get("/api/categories?type=INCOME").cookie(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].type", everyItem(is("INCOME"))))
				.andExpect(jsonPath("$[*].name", contains("월급", "상여금", "용돈", "기타")));
		mvc.perform(get("/api/payment-methods").cookie(session))
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].name").value("현금"))
				.andExpect(jsonPath("$[1].name").value("계좌이체"));
		assertThat(jdbc.sql("select count(*) from category c join users u on u.id=c.user_id where u.email=? and c.type='EXPENSE'")
				.param(INITIAL_EMAIL).query(Long.class).single()).isEqualTo(9);
		assertThat(jdbc.sql("select count(*) from category c join users u on u.id=c.user_id where u.email=? and c.type='INCOME'")
				.param(INITIAL_EMAIL).query(Long.class).single()).isEqualTo(4);
		var nextCsrf = login.getCookie("XSRF-TOKEN");
		mvc.perform(post("/api/auth/logout").cookie(session, nextCsrf).header("X-XSRF-TOKEN", nextCsrf.getValue()))
				.andExpect(status().isNoContent());
	}

	@Test
	void acceptsEightCharactersWithoutBirthdayAndRejectsCaseVariants() throws Exception {
		var csrf = csrfCookie();
		var request = new SignupRequest("short@example.test", "12345678", "사용자", null);
		mvc.perform(signup(request, csrf)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.birthday").isEmpty());
		for (String email : new String[]{request.email(), " SHORT@EXAMPLE.TEST ", INITIAL_EMAIL.toUpperCase()}) {
			mvc.perform(signup(new SignupRequest(email, PASSWORD, "사용자", null), csrf))
					.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
		}
	}

	@Test
	void concurrentCaseVariantsCreateOneAccount() throws Exception {
		var csrf = csrfCookie();
		try (var executor = Executors.newFixedThreadPool(2)) {
			var first = executor.submit(() -> attempt("race@example.test", csrf));
			var second = executor.submit(() -> attempt("Race@example.test", csrf));
			assertThat(new Integer[]{first.get(), second.get()}).containsExactlyInAnyOrder(201, 409);
		}
	}

	private int attempt(String email, Cookie csrf) throws Exception {
		var request = new SignupRequest(email, PASSWORD, "동시 가입", null);
		return mvc.perform(signup(request, csrf)).andReturn().getResponse().getStatus();
	}

	@Test
	void checksCsrfBeforeDisclosingDuplicates() throws Exception {
		var existing = new SignupRequest(INITIAL_EMAIL, PASSWORD, "사용자", null);
		mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
						.content(mapper.writeValueAsBytes(existing)))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
		mvc.perform(post("/api/auth/signup").cookie(csrfCookie()).header("X-XSRF-TOKEN", "invalid")
						.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(existing)))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
	}

	@Test
	void rejectsInvalidFieldsWithoutExposingCredentials() throws Exception {
		var invalid = new SignupRequest("invalid", "1234567", " ", null);
		var result = mvc.perform(signup(invalid, csrfCookie()))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors.length()").value(3)).andReturn().getResponse();
		assertThat(result.getContentAsString()).contains("email", "password", "name").doesNotContain("1234567");
	}

	private Cookie csrfCookie() throws Exception {
		return mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk())
				.andReturn().getResponse().getCookie("XSRF-TOKEN");
	}

	private MockHttpServletRequestBuilder signup(SignupRequest request, Cookie csrf) throws Exception {
		return post("/api/auth/signup").cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue())
				.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(request));
	}
}
