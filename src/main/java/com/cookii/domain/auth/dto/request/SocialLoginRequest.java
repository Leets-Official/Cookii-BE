package com.cookii.domain.auth.dto.request;

import com.cookii.domain.auth.enums.DevicePlatform;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SocialLoginRequest(
		@Schema(description = "Google ID 토큰 / Kakao 액세스 토큰 / Apple 인가 코드")
		@NotBlank(message = "소셜 인증 정보가 필요합니다.")
		@Size(max = 8192)
		String token,

		@NotBlank(message = "기기 ID가 필요합니다.")
		@Size(max = 100)
		String deviceId,

		@NotNull(message = "기기 플랫폼이 필요합니다.")
		DevicePlatform platform
) {
	// 인증정보가 로그에 실수로 노출되지 않도록 반환값을 제한한다.
	@Override
	public String toString() {
		return "SocialLoginRequest[platform=" + platform + "]";
	}
}