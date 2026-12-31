package com.cookii.domain.auth.enums;

import java.util.Locale;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.status.error.ErrorStatus;

public enum SocialProvider {
	GOOGLE, APPLE, KAKAO;

	// 경로에 전달된 소셜 제공자를 확인한다.
	public static SocialProvider from(String provider) {
		try {
			return valueOf(provider.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new GeneralException(ErrorStatus.AUTH_INVALID_PROVIDER);
		}
	}
}