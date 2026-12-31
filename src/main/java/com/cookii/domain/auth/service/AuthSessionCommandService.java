package com.cookii.domain.auth.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.jwt.AuthTokenProvider;
import com.cookii.common.status.error.ErrorStatus;
import com.cookii.domain.auth.dto.request.SocialLoginRequest;
import com.cookii.domain.auth.dto.response.LoginTokens;
import com.cookii.domain.auth.entity.AuthSession;
import com.cookii.domain.auth.repository.AuthSessionRepository;
import com.cookii.domain.user.entity.User;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthSessionCommandService {

	private final AuthSessionRepository authSessionRepository;
	private final AuthTokenProvider authTokenProvider;

	/** 기존 세션을 교체하고 새로운 서비스 토큰을 발급한다. */
	public LoginTokens createSession(Long userId, SocialLoginRequest request) {
		User user = authSessionRepository.lockUser(userId)
				.orElseThrow(() -> new GeneralException(ErrorStatus.UNAUTHORIZED));

		// 한 회원의 로그인 세션은 하나만 유지한다.
		authSessionRepository.findByUser_Id(userId).ifPresent(session -> {
			authSessionRepository.delete(session);
			authSessionRepository.flush();
		});

		String sessionId = UUID.randomUUID().toString();
		String refreshToken = authTokenProvider.newRefreshToken();

		authSessionRepository.save(AuthSession.builder()
				.id(sessionId)
				.user(user)
				.refreshTokenHash(authTokenProvider.hashRefreshToken(refreshToken))
				.deviceId(request.deviceId())
				.platform(request.platform())
				.expiresAt(authTokenProvider.getRefreshTokenExpiresAt())
				.build());

		return new LoginTokens(authTokenProvider.issueAccessToken(userId, sessionId), refreshToken);
	}
}