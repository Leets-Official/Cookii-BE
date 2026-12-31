package com.cookii.domain.auth.converter;

import org.springframework.stereotype.Component;

import com.cookii.domain.auth.dto.response.LoginTokens;
import com.cookii.domain.auth.dto.response.SocialLoginResponse;

@Component
public class SocialLoginConverter {

	// 기존 회원 로그인 응답을 만든다.
	public SocialLoginResponse from(Long userId, LoginTokens tokens) {
		return new SocialLoginResponse(false, userId, tokens.accessToken(), tokens.refreshToken(), null);
	}

	// 신규 회원의 약관 동의 단계에 필요한 토큰만 반환한다.
	public SocialLoginResponse from(String signupToken) {
		return new SocialLoginResponse(true, null, null, null, signupToken);
	}
}