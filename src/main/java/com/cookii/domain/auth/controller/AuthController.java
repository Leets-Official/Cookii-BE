package com.cookii.domain.auth.controller;

import java.util.Locale;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.response.ApiResponse;
import com.cookii.common.status.error.ErrorStatus;
import com.cookii.common.status.success.SuccessStatus;
import com.cookii.domain.auth.dto.request.SocialLoginRequest;
import com.cookii.domain.auth.dto.response.SocialLoginResponse;
import com.cookii.domain.auth.service.SocialLoginCommandService;
import com.cookii.domain.user.enums.Provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Auth", description = "소셜 인증")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

	private final SocialLoginCommandService socialLoginCommandService;

	// 제공자별 인증 정보를 검증하고 서비스 로그인 결과를 반환한다.
	@Operation(summary = "소셜 로그인")
	@PostMapping("/social/{provider}")
	public ResponseEntity<ApiResponse<SocialLoginResponse>> postSocialLogin(
			@PathVariable String provider, @Valid @RequestBody SocialLoginRequest request) {
		return ApiResponse.success(SuccessStatus.SUCCESS_200,
				socialLoginCommandService.createSocialLogin(parseProvider(provider), request));
	}

	// 경로에 전달된 소셜 제공자를 확인한다.
	private Provider parseProvider(String provider) {
		try {
			return Provider.valueOf(provider.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new GeneralException(ErrorStatus.AUTH_INVALID_PROVIDER);
		}
	}
}
