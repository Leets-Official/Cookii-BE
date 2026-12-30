package com.cookii.common.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.cookii.common.response.ApiResponse;
import com.cookii.common.status.BaseStatus;
import com.cookii.common.status.error.ErrorStatus;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GeneralExceptionAdvice extends ResponseEntityExceptionHandler {

	// 서비스에서 던진 비즈니스 예외
	@ExceptionHandler(GeneralException.class)
	public ResponseEntity<ApiResponse<Object>> handleGeneralException(GeneralException e) {
		BaseStatus status = e.getErrorStatus();
		if (status.getHttpStatus().is5xxServerError()) {
			log.error("GeneralException: {}", e.getMessage(), e);
		} else {
			log.warn("GeneralException: {}", e.getMessage());
		}
		return ApiResponse.error(status);
	}

	// 잘못된 인자
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ApiResponse<Object>> handleIllegalArgumentException(IllegalArgumentException e) {
		log.error("IllegalArgumentException", e);
		return ApiResponse.error(ErrorStatus.BAD_REQUEST, "잘못된 요청입니다: " + e.getMessage());
	}

	// Null 참조
	@ExceptionHandler(NullPointerException.class)
	public ResponseEntity<ApiResponse<Object>> handleNullPointerException(NullPointerException e) {
		log.error("NullPointerException", e);
		return ApiResponse.error(ErrorStatus.INTERNAL_SERVER_ERROR, "서버에서 Null 참조 오류가 발생했습니다.");
	}

	// 그 외 모든 예외
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Object>> handleUnexpectedException(Exception e) {
		log.error("Unhandled exception", e);
		return ApiResponse.error(ErrorStatus.INTERNAL_SERVER_ERROR);
	}

	// @Valid 검증 실패: 첫 번째 필드 에러 메시지를 내려준다
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
			HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
		String message = e.getBindingResult().getFieldErrors().stream()
				.findFirst()
				.map(error -> error.getDefaultMessage())
				.orElse(ErrorStatus.BAD_REQUEST.getMessage());
		return toObjectResponse(ApiResponse.error(ErrorStatus.BAD_REQUEST, message), headers);
	}

	// 지원하지 않는 HTTP 메서드
	@Override
	protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
			HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
		return toObjectResponse(ApiResponse.error(ErrorStatus.METHOD_NOT_ALLOWED), headers);
	}

	// 나머지 Spring MVC 예외(없는 경로, 잘못된 JSON 등)도 ApiResponse 형식으로 맞춘다
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body,
			HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
		ErrorStatus status = switch (statusCode.value()) {
			case 404 -> ErrorStatus.NOT_FOUND;
			default -> statusCode.is5xxServerError() ? ErrorStatus.INTERNAL_SERVER_ERROR : ErrorStatus.BAD_REQUEST;
		};
		// HTTP 상태는 원래 값(415 등)을 유지한다
		return ResponseEntity.status(statusCode)
				.headers(headers)
				.body(ApiResponse.error(status).getBody());
	}

	// 상위 클래스의 반환 타입(ResponseEntity<Object>)에 맞춰 변환한다
	private ResponseEntity<Object> toObjectResponse(ResponseEntity<ApiResponse<Object>> response, HttpHeaders headers) {
		return ResponseEntity.status(response.getStatusCode())
				.headers(headers)
				.body(response.getBody());
	}
}
