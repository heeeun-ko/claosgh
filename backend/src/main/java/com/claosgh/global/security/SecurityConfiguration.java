package com.claosgh.global.security;

import java.io.IOException;

import com.claosgh.global.error.ErrorCode;
import com.claosgh.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.ObjectMapper;

@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class SecurityConfiguration {

	private final ObjectMapper objectMapper;

	@Bean
	PasswordEncoder passwordEncoder() {
		return new Pbkdf2PasswordEncoder("", 16, 600_000,
				Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
	}

	@Bean
	AuthenticationManager authenticationManager(UserService users, PasswordEncoder passwordEncoder) {
		var provider = new DaoAuthenticationProvider(email -> users.findByEmail(email)
				.map(LoginUser::new)
				.orElseThrow(() -> new UsernameNotFoundException("로그인 정보를 확인해 주세요.")));
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provider);
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	@Bean
	CsrfTokenRepository csrfTokenRepository(@Value("${server.servlet.session.cookie.secure:false}") boolean secure) {
		var repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
		repository.setCookieCustomizer(cookie -> {
			cookie.sameSite("Lax");
			if (secure) {
				cookie.secure(true);
			}
		});
		return repository;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository contexts,
			CsrfTokenRepository csrfTokens) {
		return http
				.securityContext(context -> context.securityContextRepository(contexts))
				.requestCache(AbstractHttpConfigurer::disable)
				.csrf(csrf -> csrf.csrfTokenRepository(csrfTokens)
						.csrfTokenRequestHandler(new HeaderOnlyCsrfHandler()))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.GET, "/api/auth/csrf", "/actuator/health").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/signup").permitAll()
						.anyRequest().authenticated())
				.exceptionHandling(errors -> errors
						.authenticationEntryPoint((request, response, ex) -> writeProblem(response, ErrorCode.UNAUTHORIZED))
						.accessDeniedHandler((request, response, ex) -> writeProblem(response, ErrorCode.CSRF_INVALID)))
				.logout(logout -> logout
						.logoutUrl("/api/auth/logout")
						.logoutSuccessHandler((request, response, authentication) -> {
							if (authentication == null) {
								writeProblem(response, ErrorCode.UNAUTHORIZED);
								return;
							}
							response.setStatus(HttpServletResponse.SC_NO_CONTENT);
						}))
				.build();
	}

	private void writeProblem(HttpServletResponse response, ErrorCode error) throws IOException {
		var problem = error.problem();
		response.setStatus(problem.getStatus());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		objectMapper.writeValue(response.getOutputStream(), problem);
	}

	private static class HeaderOnlyCsrfHandler extends CsrfTokenRequestAttributeHandler {

		@Override
		public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
			return request.getHeader(csrfToken.getHeaderName());
		}
	}
}
