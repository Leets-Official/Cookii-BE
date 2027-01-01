package com.cookii.domain.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.status.error.ErrorStatus;
import com.cookii.domain.auth.dto.response.VerifiedSocialIdentity;
import com.cookii.domain.user.enums.Provider;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

@Component
public class SocialTokenVerifier {

	private static final String GOOGLE_KEYS = "https://www.googleapis.com/oauth2/v3/certs";
	private static final String APPLE_ISSUER = "https://appleid.apple.com";
	private static final String APPLE_KEYS = APPLE_ISSUER + "/auth/keys";
	private static final String APPLE_TOKEN = APPLE_ISSUER + "/auth/token";
	private static final String KAKAO_TOKEN_INFO = "https://kapi.kakao.com/v1/user/access_token_info";

	private final String googleClientId;
	private final String kakaoAppId;
	private final String appleClientId;
	private final String appleTeamId;
	private final String appleKeyId;
	private final String applePrivateKeyBase64;
	private final String appleRedirectUri;
	private final RestClient restClient;
	private final JwtDecoder googleDecoder;
	private final JwtDecoder appleDecoder;

	@Autowired
	public SocialTokenVerifier(
			@Value("${cookii.auth.google.client-id}") String googleClientId,
			@Value("${cookii.auth.kakao.app-id}") String kakaoAppId,
			@Value("${cookii.auth.apple.client-id}") String appleClientId,
			@Value("${cookii.auth.apple.team-id}") String appleTeamId,
			@Value("${cookii.auth.apple.key-id}") String appleKeyId,
			@Value("${cookii.auth.apple.private-key-base64}") String applePrivateKeyBase64,
			@Value("${cookii.auth.apple.redirect-uri}") String appleRedirectUri) {
		this(googleClientId, kakaoAppId, appleClientId, appleTeamId, appleKeyId, applePrivateKeyBase64,
				appleRedirectUri, createRestClient(), createDecoder(GOOGLE_KEYS), createDecoder(APPLE_KEYS));
	}

	// 외부 통신과 공개키 검증은 테스트에서 대체할 수 있도록 분리한다.
	SocialTokenVerifier(String googleClientId, String kakaoAppId, String appleClientId, String appleTeamId,
			String appleKeyId, String applePrivateKeyBase64, String appleRedirectUri, RestClient restClient,
			JwtDecoder googleDecoder, JwtDecoder appleDecoder) {
		this.googleClientId = googleClientId;
		this.kakaoAppId = kakaoAppId;
		this.appleClientId = appleClientId;
		this.appleTeamId = appleTeamId;
		this.appleKeyId = appleKeyId;
		this.applePrivateKeyBase64 = applePrivateKeyBase64;
		this.appleRedirectUri = appleRedirectUri;
		this.restClient = restClient;
		this.googleDecoder = googleDecoder;
		this.appleDecoder = appleDecoder;
	}

	// 제공자마다 정해진 인증 정보를 검증하고 고유 회원 식별자만 반환한다.
	public VerifiedSocialIdentity verify(Provider provider, String token) {
		try {
			return switch (provider) {
				case GOOGLE -> verifyGoogle(token);
				case KAKAO -> verifyKakao(token);
				case APPLE -> verifyApple(token);
			};
		} catch (BadJwtException e) {
			throw new GeneralException(ErrorStatus.AUTH_INVALID_TOKEN);
		} catch (RestClientResponseException e) {
			HttpStatusCode status = e.getStatusCode();
			if (provider == Provider.KAKAO && status.value() == 400 && isKakaoProviderUnavailable(e)) {
				throw new GeneralException(ErrorStatus.AUTH_PROVIDER_UNAVAILABLE);
			}
			if (status.value() == 400 || status.value() == 401 || status.value() == 403) {
				throw new GeneralException(ErrorStatus.AUTH_INVALID_TOKEN);
			}
			throw new GeneralException(ErrorStatus.AUTH_PROVIDER_UNAVAILABLE);
		} catch (JwtException | RestClientException e) {
			throw new GeneralException(ErrorStatus.AUTH_PROVIDER_UNAVAILABLE);
		}
	}

	// Kakao는 서버 내부 오류와 서비스 점검도 HTTP 400으로 반환한다.
	private boolean isKakaoProviderUnavailable(RestClientResponseException exception) {
		try {
			KakaoError error = exception.getResponseBodyAs(KakaoError.class);
			return error != null && error.code() != null && (error.code() == -1 || error.code() == -7);
		} catch (RestClientException | IllegalStateException e) {
			// 오류 본문을 읽을 수 없으면 기존 HTTP 상태 기준으로 처리한다.
			return false;
		}
	}

	// Google 공개키, 발급자, 대상 앱 및 만료 시각을 검증한다.
	private VerifiedSocialIdentity verifyGoogle(String token) {
		requireConfigured(googleClientId);
		Jwt jwt = googleDecoder.decode(token);
		String subject = validateIdentity(jwt, googleClientId,
				Set.of("https://accounts.google.com", "accounts.google.com"));
		return new VerifiedSocialIdentity(Provider.GOOGLE, subject, null);
	}

	// Kakao 서버에서 토큰의 앱 ID와 만료 여부를 확인한다.
	private VerifiedSocialIdentity verifyKakao(String token) {
		requireConfigured(kakaoAppId);
		KakaoTokenInfo info = restClient.get()
				.uri(KAKAO_TOKEN_INFO)
				.headers(headers -> headers.setBearerAuth(token))
				.retrieve()
				.body(KakaoTokenInfo.class);

		if (info == null || info.id() == null || info.id() <= 0 || info.appId() == null
				|| !kakaoAppId.equals(info.appId().toString())
				|| info.expiresIn() == null || info.expiresIn() <= 0) {
			throw new GeneralException(ErrorStatus.AUTH_INVALID_TOKEN);
		}

		return new VerifiedSocialIdentity(Provider.KAKAO, info.id().toString(), null);
	}

	// Apple은 재사용할 수 없는 인가 코드를 서버에서 직접 교환한다.
	private VerifiedSocialIdentity verifyApple(String code) {
		requireConfigured(appleClientId, appleTeamId, appleKeyId, applePrivateKeyBase64);

		LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", appleClientId);
		form.add("client_secret", createAppleClientSecret());
		form.add("code", code);
		if (StringUtils.hasText(appleRedirectUri)) {
			form.add("redirect_uri", appleRedirectUri);
		}

		AppleTokenInfo info = restClient.post()
				.uri(APPLE_TOKEN)
				.contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.body(form)
				.retrieve()
				.body(AppleTokenInfo.class);

		if (info == null || !StringUtils.hasText(info.idToken()) || !StringUtils.hasText(info.refreshToken())) {
			throw new GeneralException(ErrorStatus.AUTH_PROVIDER_UNAVAILABLE);
		}

		Jwt jwt = appleDecoder.decode(info.idToken());
		String subject = validateIdentity(jwt, appleClientId, Set.of(APPLE_ISSUER));
		return new VerifiedSocialIdentity(Provider.APPLE, subject, info.refreshToken());
	}

	// 공개키 검증 이후에도 발급자, 대상 앱, 유효기간, 고유 식별자를 확인한다.
	private String validateIdentity(Jwt jwt, String clientId, Set<String> issuers) {
		String issuer = jwt.getClaimAsString("iss");
		String subject = jwt.getSubject();

		if (issuer == null || !issuers.contains(issuer)
				|| jwt.getAudience() == null || !jwt.getAudience().contains(clientId)
				|| jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now())
				|| !StringUtils.hasText(subject) || subject.length() > 255) {
			throw new GeneralException(ErrorStatus.AUTH_INVALID_TOKEN);
		}

		return subject;
	}

	// Apple에서 발급한 p8 키로 짧은 수명의 client secret을 생성한다.
	private String createAppleClientSecret() {
		try {
			String pem = new String(Base64.getDecoder().decode(applePrivateKeyBase64),
					StandardCharsets.US_ASCII);
			String key = pem.replace("-----BEGIN PRIVATE KEY-----", "")
					.replace("-----END PRIVATE KEY-----", "")
					.replaceAll("\\s", "");
			ECPrivateKey privateKey = (ECPrivateKey) KeyFactory.getInstance("EC")
					.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(key)));

			Instant now = Instant.now();
			JWTClaimsSet claims = new JWTClaimsSet.Builder()
					.issuer(appleTeamId)
					.subject(appleClientId)
					.audience(APPLE_ISSUER)
					.issueTime(Date.from(now))
					.expirationTime(Date.from(now.plusSeconds(300)))
					.build();

			SignedJWT secret = new SignedJWT(
					new JWSHeader.Builder(JWSAlgorithm.ES256).keyID(appleKeyId).build(), claims);
			secret.sign(new ECDSASigner(privateKey));
			return secret.serialize();
		} catch (GeneralSecurityException | JOSEException | IllegalArgumentException | ClassCastException e) {
			throw new GeneralException(ErrorStatus.AUTH_NOT_CONFIGURED);
		}
	}

	// 키가 없는 제공자의 로그인을 허용하지 않는다.
	private void requireConfigured(String... values) {
		for (String value : values) {
			if (!StringUtils.hasText(value)) {
				throw new GeneralException(ErrorStatus.AUTH_NOT_CONFIGURED);
			}
		}
	}

	// 외부 제공자 통신에 제한 시간을 설정한다.
	private static SimpleClientHttpRequestFactory createRequestFactory() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(3000);
		factory.setReadTimeout(5000);
		return factory;
	}

	// 외부 인증 확인에 사용하는 HTTP 클라이언트를 구성한다.
	private static RestClient createRestClient() {
		return RestClient.builder().requestFactory(createRequestFactory()).build();
	}

	// 정해진 제공자의 공개키로만 JWT의 서명을 검증한다.
	private static JwtDecoder createDecoder(String jwkSetUri) {
		return NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
				.restOperations(new RestTemplate(createRequestFactory()))
				.build();
	}

	// 외부 응답은 필요한 항목만 사용하고 나머지는 무시한다.
	@JsonIgnoreProperties(ignoreUnknown = true)
	private record KakaoTokenInfo(Long id, @JsonProperty("app_id") Long appId,
			@JsonProperty("expires_in") Integer expiresIn) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record KakaoError(Integer code) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record AppleTokenInfo(@JsonProperty("id_token") String idToken,
			@JsonProperty("refresh_token") String refreshToken) {
	}
}