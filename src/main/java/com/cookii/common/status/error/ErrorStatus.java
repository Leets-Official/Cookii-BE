package com.cookii.common.status.error;

import org.springframework.http.HttpStatus;

import com.cookii.common.status.BaseStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorStatus implements BaseStatus {

	BAD_REQUEST("COMM_400", HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
	UNAUTHORIZED("COMM_401", HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
	FORBIDDEN("COMM_403", HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
	NOT_FOUND("COMM_404", HttpStatus.NOT_FOUND, "요청한 대상을 찾을 수 없습니다."),
	METHOD_NOT_ALLOWED("COMM_405", HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
	CONNECT_CODE_LOCKED("COUPLE_429", HttpStatus.TOO_MANY_REQUESTS, "커플 코드를 여러 번 잘못 입력했습니다. 10분 후 다시 시도해주세요."),
	INTERNAL_SERVER_ERROR("COMM_500", HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

	private final String code;
	private final HttpStatus httpStatus;
	private final String message;
}
