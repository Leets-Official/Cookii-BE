package com.cookii.domain.auth.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cookii.common.jwt.AuthTokenProvider;
import com.cookii.domain.auth.converter.SocialLoginConverter;
import com.cookii.domain.auth.dto.request.SocialLoginRequest;
import com.cookii.domain.auth.dto.response.SocialLoginResponse;
import com.cookii.domain.auth.dto.response.VerifiedSocialIdentity;
import com.cookii.domain.auth.entity.SocialAccount;
import com.cookii.domain.auth.enums.SocialProvider;
import com.cookii.domain.auth.repository.SocialAccountRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class SocialLoginCommandService {

	private final SocialAccountRepository socialAccountRepository;
	private final SocialLoginConverter socialLoginConverter;
	private final SocialTokenVerifier socialTokenVerifier;
	private final AuthTokenProvider authTokenProvider;
	private final AuthSessionCommandService authSessionCommandService;

	/** 소셜 인증 후 기존 회원과 신규 회원의 로그인 흐름을 분기한다. */
	public SocialLoginResponse createSocialLogin(SocialProvider provider, SocialLoginRequest request) {
		authTokenProvider.validateConfiguration();
		VerifiedSocialIdentity identity = socialTokenVerifier.verify(provider, request.token());

		Optional<SocialAccount> account = socialAccountRepository.findByProviderAndProviderUserId(
				identity.provider(), identity.providerUserId());

		// 약관 동의 전에는 회원이나 로그인 세션을 생성하지 않는다.
		if (account.isEmpty()) {
			return socialLoginConverter.from(authTokenProvider.issueSignupToken(identity.provider().name(),
					identity.providerUserId(), identity.providerRefreshToken(), request.deviceId(), request.platform().name()));
		}

		SocialAccount socialAccount = account.get();
		Long userId = socialAccount.getUser().getId();

		// Apple에서 받은 연결 해제용 토큰은 암호화해서 저장한다.
		if (identity.providerRefreshToken() != null) {
			socialAccount.updateRefreshToken(
					authTokenProvider.encryptProviderRefreshToken(identity.providerRefreshToken()));
		}

		return socialLoginConverter.from(userId, authSessionCommandService.createSession(userId, request));
	}
}