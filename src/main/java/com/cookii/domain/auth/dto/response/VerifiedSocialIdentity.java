package com.cookii.domain.auth.dto.response;

import com.cookii.domain.user.enums.Provider;

// 외부 제공자에서 검증한 회원 식별 정보. 로그 및 API 응답에 노출하지 않는다.
public record VerifiedSocialIdentity(
		Provider provider,
		String providerUserId,
		String providerRefreshToken
) {
	@Override
	public String toString() {
		return "VerifiedSocialIdentity[provider=" + provider + "]";
	}
}