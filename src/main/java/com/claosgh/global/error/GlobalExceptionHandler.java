package com.claosgh.global.error;

import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(ConstraintViolationException.class)
	ProblemDetail handleConstraintViolation(ConstraintViolationException exception) {
		if ("uk_category_user_type_name".equals(exception.getConstraintName())) {
			return ErrorCode.DUPLICATE_NAME.problem();
		}
		throw exception;
	}

	@ExceptionHandler(BusinessException.class)
	ProblemDetail handleBusinessException(BusinessException exception) {
		return exception.getCode().problem();
	}

	@ExceptionHandler(InvalidFieldException.class)
	ProblemDetail handleInvalidField(InvalidFieldException exception) {
		var problem = ErrorCode.VALIDATION_FAILED.problem();
		problem.setProperty("errors", List.of(new InputError(exception.getField(), exception.getMessage())));
		return problem;
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleExceptionInternal(
			Exception exception, @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail problem;
		if (status.equals(HttpStatus.BAD_REQUEST)) {
			problem = ErrorCode.VALIDATION_FAILED.problem();
			problem.setProperty("errors", inputErrors(exception));
		} else if (status.equals(HttpStatus.NOT_FOUND)) {
			problem = ErrorCode.NOT_FOUND.problem();
		} else {
			problem = ProblemDetail.forStatus(status);
			String code = status instanceof HttpStatus known ? known.name() : "HTTP_" + status.value();
			problem.setProperty("code", code);
		}
		return super.handleExceptionInternal(exception, problem, headers, status, request);
	}

	private List<InputError> inputErrors(Exception exception) {
		return switch (exception) {
			case MethodArgumentNotValidException invalid -> invalid.getBindingResult().getAllErrors().stream()
					.map(error -> new InputError(error instanceof FieldError field ? field.getField() : "body",
							error.getDefaultMessage()))
					.toList();
			case HandlerMethodValidationException invalid -> invalid.getParameterValidationResults().stream()
					.flatMap(result -> result.getResolvableErrors().stream()
							.map(error -> new InputError(result.getMethodParameter().getParameterName(),
									error.getDefaultMessage())))
					.toList();
			case MissingServletRequestParameterException missing ->
					List.of(new InputError(missing.getParameterName(), "필수 값입니다."));
			case MethodArgumentTypeMismatchException mismatch ->
					List.of(new InputError(mismatch.getName(), "입력 형식을 확인해 주세요."));
			case HttpMessageNotReadableException unreadable
					when unreadable.getMostSpecificCause() instanceof InvalidFieldException invalid ->
					List.of(new InputError(invalid.getField(), invalid.getMessage()));
			case HttpMessageNotReadableException unreadable
					when unreadable.getCause() instanceof JacksonException json && !json.getPath().isEmpty() ->
					List.of(new InputError(jsonField(json), "입력 형식을 확인해 주세요."));
			default -> List.of(new InputError("body", "요청 본문 형식을 확인해 주세요."));
		};
	}

	private String jsonField(JacksonException exception) {
		var field = new StringBuilder();
		for (var part : exception.getPath()) {
			if (part.getPropertyName() != null) {
				if (!field.isEmpty()) {
					field.append('.');
				}
				field.append(part.getPropertyName());
			} else if (part.getIndex() >= 0) {
				field.append('[').append(part.getIndex()).append(']');
			}
		}
		return field.isEmpty() ? "body" : field.toString();
	}

	record InputError(String field, String message) {
	}
}
