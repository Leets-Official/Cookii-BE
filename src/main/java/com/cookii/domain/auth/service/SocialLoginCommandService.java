package com.cookii.domain.auth.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.cookii.common.jwt.AuthTokenProvider;
import com.cookii.domain.auth.converter.SocialLoginConverter;
import com.cookii.domain.auth.dto.request.SocialLoginRequest;
import com.cookii.domain.auth.dto.response.SocialLoginResponse;
import com.cookii.domain.auth.dto.response.VerifiedSocialIdentity;
import com.cookii.domain.auth.repository.SocialAccountRepository;
import com.cookii.domain.user.entity.SocialAccount;
import com.cookii.domain.user.enums.Provider;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SocialLoginCommandService {

	private final SocialAccountRepository socialAccountRepository;
	private final SocialLoginConverter socialLoginConverter;
	private final SocialTokenVerifier socialTokenVerifier;
	private final AuthTokenProvider authTokenProvider;
	private final AuthSessionCommandService authSessionCommandService;
	private final TransactionTemplate transactionTemplate;

	/** 소셜 인증 후 기존 회원과 신규 회원의 로그인 흐름을 분기한다. */
	public SocialLoginResponse createSocialLogin(Provider provider, SocialLoginRequest request) {
		authTokenProvider.validateConfiguration();
		VerifiedSocialIdentity identity = socialTokenVerifier.verify(provider, request.token());

		// 외부 토큰 검증이 끝난 뒤에만 DB 트랜잭션을 시작한다.
		return transactionTemplate.execute(status -> processVerifiedLogin(identity, request));
	}

	/** 계정 조회와 토큰 저장, 세션 교체를 하나의 트랜잭션에서 처리한다. */
	private SocialLoginResponse processVerifiedLogin(VerifiedSocialIdentity identity, SocialLoginRequest request) {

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