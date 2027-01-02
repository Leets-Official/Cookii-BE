package com.cookii.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.status.error.ErrorStatus;
import com.cookii.domain.auth.dto.response.VerifiedSocialIdentity;
import com.cookii.domain.user.enums.Provider;

class SocialTokenVerifierTests {

	private static final String GOOGLE_ID = "google-client";
	private static final String APPLE_ID = "apple-client";

	private final JwtDecoder googleDecoder = mock(JwtDecoder.class);
	private final JwtDecoder appleDecoder = mock(JwtDecoder.class);

	private MockRestServiceServer server;
	private RestClient client;
	private SocialTokenVerifier verifier;

	@BeforeEach
	void setUp() throws Exception {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		client = builder.build();

		// 실제 Apple 키 대신 테스트에서 생성한 EC 키만 사용한다.
		KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
		generator.initialize(new ECGenParameterSpec("secp256r1"));
		String pem = "-----BEGIN PRIVATE KEY-----\n"
				+ Base64.getEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded())
				+ "\n-----END PRIVATE KEY-----";
		String key = Base64.getEncoder().encodeToString(pem.getBytes(StandardCharsets.US_ASCII));

		verifier = new SocialTokenVerifier(GOOGLE_ID, "1234", APPLE_ID, "team-id", "key-id",
				key, "", client, googleDecoder, appleDecoder);
	}

	@Test
	void googleAcceptsOnlyIdentityForConfiguredClient() {
		when(googleDecoder.decode("valid")).thenReturn(jwt("https://accounts.google.com", GOOGLE_ID, "google-user"));
		when(googleDecoder.decode("wrong-audience")).thenReturn(jwt("https://accounts.google.com", "other", "google-user"));
		when(googleDecoder.decode("wrong-issuer")).thenReturn(jwt("https://other.example", GOOGLE_ID, "google-user"));

		assertThat(verifier.verify(Provider.GOOGLE, "valid").providerUserId()).isEqualTo("google-user");
		assertInvalid(Provider.GOOGLE, "wrong-audience");
		assertInvalid(Provider.GOOGLE, "wrong-issuer");
	}

	@Test
	void kakaoChecksAppIdAndTokenExpiry() {
		server.expect(requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header("Authorization", "Bearer valid"))
				.andRespond(withSuccess("""
						{"id":123456789,"app_id":1234,"expires_in":300}
						""", MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
				.andRespond(withSuccess("""
						{"id":123456789,"app_id":9999,"expires_in":300}
						""", MediaType.APPLICATION_JSON));

		assertThat(verifier.verify(Provider.KAKAO, "valid").providerUserId()).isEqualTo("123456789");
		assertInvalid(Provider.KAKAO, "wrong-app");
		server.verify();
	}

	@Test
	void kakaoDistinguishesProviderErrorsFromInvalidTokens() {
		// 같은 HTTP 400 응답에서도 Kakao 오류 코드에 따라 다른 예외를 반환한다.
		for (int code : List.of(-1, -7, -2)) {
			server.expect(requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
					.andRespond(withStatus(HttpStatus.BAD_REQUEST)
							.contentType(MediaType.APPLICATION_JSON)
							.body("{\"code\":" + code + ",\"msg\":\"error\"}"));
		}
		server.expect(requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED)
						.contentType(MediaType.APPLICATION_JSON).body("{\"code\":-401}"));
		server.expect(requestTo("https://kapi.kakao.com/v1/user/access_token_info"))
				.andRespond(withStatus(HttpStatus.BAD_REQUEST)
						.contentType(MediaType.APPLICATION_JSON).body("invalid json"));

		for (int code : List.of(-1, -7)) {
			assertThatThrownBy(() -> verifier.verify(Provider.KAKAO, "token"))
					.isInstanceOfSatisfying(GeneralException.class,
							e -> assertThat(e.getErrorStatus()).isEqualTo(ErrorStatus.AUTH_PROVIDER_UNAVAILABLE));
		}
		assertInvalid(Provider.KAKAO, "token");
		assertInvalid(Provider.KAKAO, "token");
		assertInvalid(Provider.KAKAO, "token");
		server.verify();
	}

	@Test
	void appleExchangesAuthorizationCodeAndVerifiesIdentity() {
		server.expect(requestTo("https://appleid.apple.com/auth/token"))
				.andExpect(method(HttpMethod.POST))
				.andRespond(withSuccess("""
						{"id_token":"apple-id-token","refresh_token":"apple-refresh"}
						""", MediaType.APPLICATION_JSON));

		when(appleDecoder.decode("apple-id-token"))
				.thenReturn(jwt("https://appleid.apple.com", APPLE_ID, "apple-user"));

		VerifiedSocialIdentity identity = verifier.verify(Provider.APPLE, "authorization-code");
		assertThat(identity.providerUserId()).isEqualTo("apple-user");
		assertThat(identity.providerRefreshToken()).isEqualTo("apple-refresh");
		server.verify();
	}

	@Test
	void missingProviderConfigurationFailsClosed() {
		SocialTokenVerifier unconfigured = new SocialTokenVerifier("", "", "", "", "", "",
				"", client, googleDecoder, appleDecoder);

		assertThatThrownBy(() -> unconfigured.verify(Provider.GOOGLE, "token"))
				.isInstanceOfSatisfying(GeneralException.class,
						e -> assertThat(e.getErrorStatus()).isEqualTo(ErrorStatus.AUTH_NOT_CONFIGURED));
	}

	// 외부 공개키 검증이 완료된 토큰의 클레임을 구성한다.
	private Jwt jwt(String issuer, String audience, String subject) {
		return Jwt.withTokenValue("jwt")
				.header("alg", "RS256")
				.issuer(issuer)
				.audience(List.of(audience))
				.subject(subject)
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(300))
				.build();
	}

	// 다른 앱이나 발급자의 토큰이 거부되는지 확인한다.
	private void assertInvalid(Provider provider, String token) {
		assertThatThrownBy(() -> verifier.verify(provider, token))
				.isInstanceOfSatisfying(GeneralException.class,
						e -> assertThat(e.getErrorStatus()).isEqualTo(ErrorStatus.AUTH_INVALID_TOKEN));
	}
}