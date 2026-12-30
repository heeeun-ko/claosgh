package com.claosgh.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import com.claosgh.PostgresTestConfiguration;
import com.claosgh.auth.dto.LoginRequest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;
import static com.claosgh.PostgresTestConfiguration.INITIAL_EMAIL;
import static com.claosgh.PostgresTestConfiguration.INITIAL_NAME;
import static com.claosgh.PostgresTestConfiguration.INITIAL_PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("prod")
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class AuthIntegrationTest {

	private static final String CSRF_COOKIE = "XSRF-TOKEN";
	private static final String CSRF_HEADER = "X-XSRF-TOKEN";
	private static final String SESSION = "SESSION";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper mapper;
	@Autowired
	private JdbcClient jdbc;

	@Test
	void recognizesHttpsForwardedByProxy() throws Exception {
		mvc.perform(get("/api/auth/csrf").header("X-Forwarded-Proto", "https"))
				.andExpect(status().isOk())
				.andExpect(header().exists("Strict-Transport-Security"));
	}

	@Test
	void anonymousRequestsHaveNoSessionAndSeeOnlyPublicEndpoints() throws Exception {
		mvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));

		for (String path : new String[]{"/api/auth/me", "/api/expenses", "/actuator", "/actuator/env", "/login"}) {
			mvc.perform(get(path))
					.andExpect(status().isUnauthorized())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
					.andExpect(jsonPath("$.status").value(401))
					.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
					.andExpect(cookie().doesNotExist(SESSION));
		}

		var csrf = csrfCookie();
		mvc.perform(post("/api/auth/logout").cookie(csrf).header(CSRF_HEADER, csrf.getValue()))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void swaggerIsUnavailableOutsideLocalEvenWithAnAuthenticatedSession() throws Exception {
		var login = login(csrfCookie());
		var session = login.getCookie(SESSION);
		var csrf = login.getCookie(CSRF_COOKIE);
		for (String path : new String[]{"/swagger-ui/index.html", "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config"}) {
			mvc.perform(get(path)).andExpect(status().isUnauthorized());
			mvc.perform(get(path).cookie(session)).andExpect(status().isNotFound());
		}
		mvc.perform(post("/api/auth/logout").cookie(session, csrf).header(CSRF_HEADER, csrf.getValue()))
				.andExpect(status().isNoContent());
	}

	@Test
	void anyoneCanSignUpWithOnlyEmailPasswordAndName() throws Exception {
		var csrf = csrfCookie();
		mvc.perform(post("/api/auth/signup").cookie(csrf).header(CSRF_HEADER, csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON).content("""
								{"email":"public@example.test","password":"12345678","name":"테스트"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("public@example.test"))
				.andExpect(jsonPath("$.birthday").isEmpty())
				.andExpect(cookie().doesNotExist(SESSION));
	}

	@Test
	void loginRequiresMatchingCookieAndHeader() throws Exception {
		var csrf = csrfCookie();
		for (var request : new MockHttpServletRequestBuilder[]{
				loginRequest().header(CSRF_HEADER, csrf.getValue()),
				loginRequest().cookie(csrf),
				loginRequest().cookie(csrf).header(CSRF_HEADER, "invalid"),
				loginRequest().cookie(csrf).param("_csrf", csrf.getValue())}) {
			mvc.perform(request)
					.andExpect(status().isForbidden())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
					.andExpect(jsonPath("$.status").value(403))
					.andExpect(jsonPath("$.code").value("CSRF_INVALID"))
					.andExpect(cookie().doesNotExist(SESSION));
		}
	}

	@Test
	void unknownEmailAndWrongPasswordHaveIdenticalResponses() throws Exception {
		var csrf = csrfCookie();
		String wrongPassword = failedLogin(csrf, new LoginRequest(INITIAL_EMAIL, "incorrect"));
		String unknownEmail = failedLogin(csrf, new LoginRequest("unknown@example.test", INITIAL_PASSWORD));
		assertThat(unknownEmail).isEqualTo(wrongPassword);
	}

	@Test
	void emptyCredentialsReturnFieldErrors() throws Exception {
		var csrf = csrfCookie();
		mvc.perform(post("/api/auth/login").cookie(csrf).header(CSRF_HEADER, csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors.length()").value(2))
				.andExpect(cookie().doesNotExist(SESSION));
	}

	@Test
	void sessionsExpireAfterThirtyDaysOfInactivity() throws Exception {
		var session = login(csrfCookie()).getCookie(SESSION);
		simulateIdleDays(29);
		mvc.perform(get("/api/auth/me").cookie(session)).andExpect(status().isOk());
		simulateIdleDays(2);
		mvc.perform(get("/api/auth/me").cookie(session)).andExpect(status().isOk());
		simulateIdleDays(31);
		mvc.perform(get("/api/auth/me").cookie(session))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	private void simulateIdleDays(int days) {
		long elapsed = Duration.ofDays(days).toMillis();
		int updated = jdbc.sql("""
				update spring_session
				set last_access_time = last_access_time - ?, expiry_time = expiry_time - ?
				where principal_name = ?
				""").params(elapsed, elapsed, INITIAL_EMAIL).update();
		assertThat(updated).isOne();
	}

	@Test
	void jdbcSessionIsRotatedOnLoginAndInvalidatedOnLogout() throws Exception {
		var csrf = csrfCookie();
		var first = login(csrf);
		var session = first.getCookie(SESSION);
		var nextCsrf = first.getCookie(CSRF_COOKIE);
		assertThat(nextCsrf.getValue().equals(csrf.getValue())).isFalse();
		assertThat(jdbc.sql("select max_inactive_interval from spring_session where principal_name = ?")
				.param(INITIAL_EMAIL).query(Long.class).single()).isEqualTo(Duration.ofDays(30).toSeconds());
		assertThat(jdbc.sql("select attribute_name from spring_session_attributes").query(String.class).list())
				.contains("SPRING_SECURITY_CONTEXT");

		var second = login(nextCsrf, session);
		var newSession = second.getCookie(SESSION);
		var newCsrf = second.getCookie(CSRF_COOKIE);
		assertThat(newSession.getValue().equals(session.getValue())).isFalse();
		mvc.perform(get("/api/auth/me").cookie(session)).andExpect(status().isUnauthorized());

		mvc.perform(post("/api/auth/logout").cookie(newSession, newCsrf))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("CSRF_INVALID"));
		mvc.perform(get("/api/auth/me").cookie(newSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.email").value(INITIAL_EMAIL))
				.andExpect(jsonPath("$.name").value(INITIAL_NAME))
				.andExpect(jsonPath("$.birthday").hasJsonPath())
				.andExpect(jsonPath("$.password").doesNotHaveJsonPath())
				.andExpect(jsonPath("$.passwordHash").doesNotHaveJsonPath());

		mvc.perform(post("/api/auth/logout").cookie(newSession, newCsrf).header(CSRF_HEADER, newCsrf.getValue()))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge(SESSION, 0))
				.andExpect(cookie().maxAge(CSRF_COOKIE, 0));
		mvc.perform(get("/api/auth/me").cookie(newSession)).andExpect(status().isUnauthorized());
		assertThat(jdbc.sql("select count(*) from spring_session").query(Long.class).single()).isZero();
		assertThat(jdbc.sql("select count(*) from spring_session_attributes").query(Long.class).single()).isZero();
	}

	private Cookie csrfCookie() throws Exception {
		var response = mvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.headerName").value(CSRF_HEADER))
				.andExpect(cookie().exists(CSRF_COOKIE))
				.andExpect(cookie().secure(CSRF_COOKIE, true))
				.andExpect(cookie().httpOnly(CSRF_COOKIE, false))
				.andExpect(cookie().sameSite(CSRF_COOKIE, "Lax"))
				.andExpect(cookie().doesNotExist(SESSION))
				.andReturn().getResponse();
		return response.getCookie(CSRF_COOKIE);
	}

	private MockHttpServletRequestBuilder loginRequest() {
		return post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(mapper.writeValueAsBytes(new LoginRequest(INITIAL_EMAIL, INITIAL_PASSWORD)));
	}

	private MockHttpServletResponse login(Cookie csrf, Cookie... cookies) throws Exception {
		var request = loginRequest().cookie(csrf).header(CSRF_HEADER, csrf.getValue());
		if (cookies.length > 0) {
			request.cookie(cookies);
		}
		return mvc.perform(request)
				.andExpect(status().isNoContent())
				.andExpect(content().string(""))
				.andExpect(cookie().exists(SESSION))
				.andExpect(cookie().secure(SESSION, true))
				.andExpect(cookie().httpOnly(SESSION, true))
				.andExpect(cookie().sameSite(SESSION, "Lax"))
				.andExpect(cookie().exists(CSRF_COOKIE))
				.andReturn().getResponse();
	}

	private String failedLogin(Cookie csrf, LoginRequest credentials) throws Exception {
		return mvc.perform(post("/api/auth/login").cookie(csrf).header(CSRF_HEADER, csrf.getValue())
						.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(credentials)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("LOGIN_FAILED"))
				.andExpect(cookie().doesNotExist(SESSION))
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}
}
