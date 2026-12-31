package com.claosgh.global;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.claosgh.global.error.ErrorCode;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;

@Configuration(proxyBeanMethods = false)
@Profile("local & !prod & !test")
public class OpenApiConfiguration {

	@Bean
	@Order(1)
	SecurityFilterChain swaggerSecurity(HttpSecurity http, CsrfTokenRepository tokens) {
		// Swagger UI가 처음 열릴 때 쿠키를 발급하고, 이후 요청은 springdoc이 최신 쿠키를 헤더에 담는다.
		var handler = new CsrfTokenRequestAttributeHandler();
		handler.setCsrfRequestAttributeName(null);
		return http.securityMatcher("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml")
				.csrf(csrf -> csrf.csrfTokenRepository(tokens).csrfTokenRequestHandler(handler))
				.authorizeHttpRequests(auth -> auth.requestMatchers(HttpMethod.GET, "/**").permitAll()
						.anyRequest().denyAll())
				.build();
	}

	@Bean
	OpenAPI claosghApi() {
		var info = new Info().title("Claosgh 가계부 API").version("2단계 · 수입 기록")
				.description("""
						**인증 → 회원가입**에서 이메일, 비밀번호, 이름으로 계정을 만들 수 있습니다.
						**인증 → 로그인**에서 예시를 본인 계정의 이메일과 비밀번호로 바꾸고 **Execute**를 누르세요.
						204가 나오면 설정에서 카테고리와 결제수단 ID를 확인하고 **지출** 또는 **수입**을 등록하세요.
						**수입**은 카테고리 목록에서 type을 INCOME으로 선택하세요. 입금 수단은 현금·계좌이체 중 선택하거나 생략할 수 있습니다.
						**캘린더**와 **카드 탭**에서 사용 월별 지출과 실적을, **카드값**에서 결제 예정 월별 회차를 확인할 수 있습니다.

						브라우저가 세션 쿠키를 유지하고 Swagger UI가 CSRF 헤더를 자동으로 보냅니다.
						로그아웃 후 다시 로그인할 때는 페이지를 새로고침하세요.
						""");
		return new OpenAPI().info(info).tags(List.of(
				new Tag().name("인증"), new Tag().name("카테고리"),
				new Tag().name("결제수단"), new Tag().name("사람"),
				new Tag().name("지출"), new Tag().name("수입"), new Tag().name("카드값"),
				new Tag().name("캘린더"), new Tag().name("카드 탭")));
	}

	@Bean
	OpenApiCustomizer apiResponses() {
		return api -> {
			// 로그아웃은 컨트롤러 대신 Spring Security의 LogoutFilter가 처리한다.
			var logout = new Operation().operationId("logout").addTagsItem("인증").summary("로그아웃")
					.description("현재 세션을 폐기하고 세션과 CSRF 쿠키를 만료시킵니다.")
					.responses(new ApiResponses().addApiResponse("204", new ApiResponse().description("로그아웃 성공")));
			api.path("/api/auth/logout", new PathItem().post(logout));
			api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
				if (path.equals("/api/auth/signup")) {
					addError(operation, ErrorCode.DUPLICATE_EMAIL);
				} else if (!path.equals("/api/auth/csrf")) {
					addError(operation, path.equals("/api/auth/login") ? ErrorCode.LOGIN_FAILED : ErrorCode.UNAUTHORIZED);
				}
				if (method != PathItem.HttpMethod.GET) {
					addError(operation, ErrorCode.CSRF_INVALID);
				}
				if (operation.getRequestBody() != null || (operation.getParameters() != null && !operation.getParameters().isEmpty())) {
					addError(operation, ErrorCode.VALIDATION_FAILED);
				}
				if (path.contains("{id}") || (method == PathItem.HttpMethod.POST
						&& (path.equals("/api/expenses") || path.equals("/api/incomes")))) {
					addError(operation, ErrorCode.NOT_FOUND);
				}
				if (path.endsWith("/order")) {
					addError(operation, ErrorCode.SETTINGS_CHANGED);
				}
				if (path.startsWith("/api/categories") && (method == PathItem.HttpMethod.POST || method == PathItem.HttpMethod.PUT)) {
					addError(operation, ErrorCode.DUPLICATE_NAME);
				}
			}));
		};
	}

	private static void addError(Operation operation, ErrorCode code) {
		var problem = code.problem();
		var example = new LinkedHashMap<String, Object>();
		example.put("type", problem.getType());
		example.put("title", problem.getTitle());
		example.put("status", problem.getStatus());
		example.put("detail", problem.getDetail());
		example.put("code", code.name());
		if (code == ErrorCode.VALIDATION_FAILED) {
			var error = operation.getRequestBody() == null
					? Map.of("field", operation.getParameters().getFirst().getName(), "message", "입력 형식을 확인해 주세요.")
					: Map.of("field", "body", "message", "요청 본문 형식을 확인해 주세요.");
			example.put("errors", List.of(error));
		}
		var content = new Content().addMediaType(APPLICATION_PROBLEM_JSON_VALUE, new MediaType().example(example));
		operation.getResponses().putIfAbsent(Integer.toString(problem.getStatus()),
				new ApiResponse().description(problem.getDetail()).content(content));
	}
}
