package com.cookii.common.jwt;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.status.error.ErrorStatus;
import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.EncryptedJWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

@Component
public class AuthTokenProvider {

	private static final String ISSUER = "cookii";
	private static final SecureRandom RANDOM = new SecureRandom();

	private final String jwtSecret;
	private final String encryptionKey;
	private final long accessTokenSeconds;
	private final long refreshTokenSeconds;
	private final long signupTokenSeconds;

	public AuthTokenProvider(
			@Value("${cookii.auth.jwt-secret}") String jwtSecret,
			@Value("${cookii.auth.encryption-key}") String encryptionKey,
			@Value("${cookii.auth.access-token-seconds}") long accessTokenSeconds,
			@Value("${cookii.auth.refresh-token-seconds}") long refreshTokenSeconds,
			@Value("${cookii.auth.signup-token-seconds}") long signupTokenSeconds) {
		this.jwtSecret = jwtSecret;
		this.encryptionKey = encryptionKey;
		this.accessTokenSeconds = accessTokenSeconds;
		this.refreshTokenSeconds = refreshTokenSeconds;
		this.signupTokenSeconds = signupTokenSeconds;
	}

	// 인증 정보를 소비하기 전에 서버의 키와 만료 설정을 확인한다.
	public void validateConfiguration() {
		byte[] signingKey = decodeKey(jwtSecret);
		byte[] encryptedTokenKey = decodeKey(encryptionKey);
		if (accessTokenSeconds <= 0 || refreshTokenSeconds <= 0 || signupTokenSeconds <= 0
				|| MessageDigest.isEqual(signingKey, encryptedTokenKey)) {
			throw new GeneralException(ErrorStatus.AUTH_NOT_CONFIGURED);
		}
	}

	// 회원과 로그인 세션을 식별하는 서비스 액세스 토큰을 발급한다.
	public String issueAccessToken(Long userId, String sessionId) {
		Instant now = Instant.now();
		JWTClaimsSet claims = new JWTClaimsSet.Builder()
				.issuer(ISSUER)
				.audience("cookii-api")
				.subject(userId.toString())
				.claim("purpose", "access")
				.claim("sid", sessionId)
				.issueTime(Date.from(now))
				.expirationTime(Date.from(now.plusSeconds(accessTokenSeconds)))
				.build();

		try {
			SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
			jwt.sign(new MACSigner(decodeKey(jwtSecret)));
			return jwt.serialize();
		} catch (JOSEException e) {
			throw new GeneralException(ErrorStatus.INTERNAL_SERVER_ERROR);
		}
	}

	// 신규 회원용 임시 토큰을 암호화해 약관 동의 단계로 전달한다.
	public String issueSignupToken(String provider, String providerUserId, String providerRefreshToken,
			String deviceId, String platform) {
		Instant now = Instant.now();
		JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
				.issuer(ISSUER)
				.audience("cookii-signup")
				.subject(providerUserId)
				.jwtID(UUID.randomUUID().toString())
				.claim("purpose", "signup")
				.claim("provider", provider)
				.claim("deviceId", deviceId)
				.claim("platform", platform)
				.issueTime(Date.from(now))
				.expirationTime(Date.from(now.plusSeconds(signupTokenSeconds)));

		if (providerRefreshToken != null) {
			claims.claim("providerRefreshToken", providerRefreshToken);
		}

		try {
			EncryptedJWT jwt = new EncryptedJWT(
					new JWEHeader(JWEAlgorithm.DIR, EncryptionMethod.A256GCM), claims.build());
			jwt.encrypt(new DirectEncrypter(decodeKey(encryptionKey)));
			return jwt.serialize();
		} catch (JOSEException e) {
			throw new GeneralException(ErrorStatus.INTERNAL_SERVER_ERROR);
		}
	}

	// 탈퇴 시 연결 해제에 사용할 외부 리프레시 토큰만 암호화한다.
	public String encryptProviderRefreshToken(String token) {
		try {
			JWEObject encrypted = new JWEObject(
					new JWEHeader(JWEAlgorithm.DIR, EncryptionMethod.A256GCM), new Payload(token));
			encrypted.encrypt(new DirectEncrypter(decodeKey(encryptionKey)));
			String result = encrypted.serialize();
			if (result.length() > 1024) {
				throw new GeneralException(ErrorStatus.AUTH_PROVIDER_UNAVAILABLE);
			}
			return result;
		} catch (JOSEException e) {
			throw new GeneralException(ErrorStatus.INTERNAL_SERVER_ERROR);
		}
	}

	// 추측할 수 없는 서비스 리프레시 토큰을 생성한다.
	public String newRefreshToken() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	// DB에는 서비스 리프레시 토큰의 SHA-256 해시만 저장한다.
	public String hashRefreshToken(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new GeneralException(ErrorStatus.INTERNAL_SERVER_ERROR);
		}
	}

	// 세션 만료 시각은 UTC로 계산한다.
	public LocalDateTime getRefreshTokenExpiresAt() {
		return LocalDateTime.ofInstant(Instant.now().plusSeconds(refreshTokenSeconds), ZoneOffset.UTC);
	}

	// Base64로 주입된 256비트 키만 허용한다.
	private byte[] decodeKey(String encoded) {
		try {
			byte[] key = Base64.getDecoder().decode(encoded);
			if (key.length != 32) {
				throw new GeneralException(ErrorStatus.AUTH_NOT_CONFIGURED);
			}
			return key;
		} catch (IllegalArgumentException e) {
			throw new GeneralException(ErrorStatus.AUTH_NOT_CONFIGURED);
		}
	}
}