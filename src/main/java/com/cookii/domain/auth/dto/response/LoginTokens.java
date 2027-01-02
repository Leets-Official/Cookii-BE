package com.cookii.domain.auth.dto.response;

// 서비스 자체 로그인 세션에서 발급하는 토큰
public record LoginTokens(String accessToken, String refreshToken) {
	// 토큰 원문을 로그에 남기지 않는다.
	@Override
	public String toString() {
		return "LoginTokens[redacted]";
	}
}