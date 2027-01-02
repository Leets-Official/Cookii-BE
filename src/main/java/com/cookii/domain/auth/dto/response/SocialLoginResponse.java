package com.cookii.domain.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SocialLoginResponse(
		boolean signupRequired,
		Long userId,
		String accessToken,
		String refreshToken,
		String signupToken
) {
	// 응답 토큰 원문을 로그에 남기지 않는다.
	@Override
	public String toString() {
		return "SocialLoginResponse[signupRequired=" + signupRequired + "]";
	}
}