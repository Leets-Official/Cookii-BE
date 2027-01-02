package com.cookii.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.jwt.AuthTokenProvider;
import com.cookii.common.status.error.ErrorStatus;
import com.cookii.domain.auth.dto.response.VerifiedSocialIdentity;
import com.cookii.domain.auth.entity.AuthSession;
import com.cookii.domain.auth.repository.AuthSessionRepository;
import com.cookii.domain.auth.repository.SocialAccountRepository;
import com.cookii.domain.auth.service.SocialTokenVerifier;
import com.cookii.domain.user.entity.SocialAccount;
import com.cookii.domain.user.entity.User;
import com.cookii.domain.user.enums.Provider;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.JWEObject;
import com.nimbusds.jose.crypto.DirectDecrypter;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.EncryptedJWT;
import com.nimbusds.jwt.SignedJWT;

import jakarta.persistence.EntityManager;

@SpringBootTest(properties = {
		"cookii.auth.jwt-secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
		"cookii.auth.encryption-key=AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE="
})
@AutoConfigureMockMvc
@Transactional
class SocialLoginApiTests {

	// 테스트 전용 키이며 운영에서는 환경변수로 별도 생성한다.
	private static final String TEST_JWT_KEY = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
	private static final String TEST_ENCRYPTION_KEY = "AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE=";
	private static final String REQUEST = """
			{"token":"provider-token","deviceId":"test-device","platform":"IOS"}
			""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private SocialAccountRepository socialAccountRepository;

	@Autowired
	private AuthSessionRepository authSessionRepository;

	@Autowired
	private AuthTokenProvider authTokenProvider;

	@MockitoBean
	private SocialTokenVerifier socialTokenVerifier;

	@Test
	void newUserReceivesOnlySignupToken() throws Exception {
		when(socialTokenVerifier.verify(Provider.GOOGLE, "provider-token"))
				.thenReturn(new VerifiedSocialIdentity(Provider.GOOGLE, "new-id", null));

		String response = login()
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isSuccess").value(true))
				.andExpect(jsonPath("$.data.signupRequired").value(true))
				.andExpect(jsonPath("$.data.signupToken").isString())
				.andExpect(jsonPath("$.data.accessToken").doesNotExist())
				.andExpect(jsonPath("$.data.refreshToken").doesNotExist())
				.andReturn().getResponse().getContentAsString();

		EncryptedJWT signupToken = EncryptedJWT.parse(JsonPath.read(response, "$.data.signupToken"));
		signupToken.decrypt(new DirectDecrypter(Base64.getDecoder().decode(TEST_ENCRYPTION_KEY)));
		assertThat(signupToken.getJWTClaimsSet().getStringClaim("purpose")).isEqualTo("signup");
		assertThat(signupToken.getJWTClaimsSet().getSubject()).isEqualTo("new-id");
		assertThat(socialAccountRepository.count()).isZero();
		assertThat(authSessionRepository.count()).isZero();
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void externalVerificationRunsOutsideTransaction() throws Exception {
		when(socialTokenVerifier.verify(Provider.GOOGLE, "provider-token"))
				.thenAnswer(invocation -> {
					// 테스트 자체의 트랜잭션 없이 실제 HTTP 진입 경로에서 외부 검증 시점을 확인한다.
					assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
					return new VerifiedSocialIdentity(Provider.GOOGLE, "new-id", null);
				});

		login().andExpect(status().isOk())
				.andExpect(jsonPath("$.data.signupRequired").value(true));
	}

	@Test
	void existingUserReceivesTokensAndSessionIsReplaced() throws Exception {
		User user = User.builder().build();
		entityManager.persist(user);
		socialAccountRepository.saveAndFlush(SocialAccount.builder()
				.user(user)
				.provider(Provider.GOOGLE)
				.providerUserId("existing-id")
				.build());

		when(socialTokenVerifier.verify(Provider.GOOGLE, "provider-token"))
				.thenReturn(new VerifiedSocialIdentity(Provider.GOOGLE, "existing-id", null));

		String firstResponse = login()
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.signupRequired").value(false))
				.andExpect(jsonPath("$.data.userId").value(user.getId()))
				.andExpect(jsonPath("$.data.signupToken").doesNotExist())
				.andReturn().getResponse().getContentAsString();

		String firstRefreshToken = JsonPath.read(firstResponse, "$.data.refreshToken");
		AuthSession firstSession = authSessionRepository.findByUser_Id(user.getId()).orElseThrow();
		String firstSessionId = firstSession.getId();
		assertThat(firstSession.getRefreshTokenHash()).isEqualTo(authTokenProvider.hashRefreshToken(firstRefreshToken));

		String secondResponse = login()
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String secondRefreshToken = JsonPath.read(secondResponse, "$.data.refreshToken");
		AuthSession secondSession = authSessionRepository.findByUser_Id(user.getId()).orElseThrow();
		SignedJWT accessToken = SignedJWT.parse(JsonPath.read(secondResponse, "$.data.accessToken"));

		assertThat(secondRefreshToken).isNotEqualTo(firstRefreshToken);
		assertThat(secondSession.getId()).isNotEqualTo(firstSessionId);
		assertThat(authSessionRepository.findById(firstSessionId)).isEmpty();
		assertThat(authSessionRepository.count()).isEqualTo(1);
		assertThat(secondSession.getRefreshTokenHash()).isEqualTo(authTokenProvider.hashRefreshToken(secondRefreshToken));
		assertThat(accessToken.verify(new MACVerifier(Base64.getDecoder().decode(TEST_JWT_KEY)))).isTrue();
		assertThat(accessToken.getJWTClaimsSet().getStringClaim("sid")).isEqualTo(secondSession.getId());
	}

	@Test
	void existingAppleUserUpdatesEncryptedRefreshToken() throws Exception {
		User user = User.builder().build();
		entityManager.persist(user);
		socialAccountRepository.saveAndFlush(SocialAccount.builder()
				.user(user)
				.provider(Provider.APPLE)
				.providerUserId("apple-id")
				.build());

		when(socialTokenVerifier.verify(Provider.APPLE, "provider-token"))
				.thenReturn(new VerifiedSocialIdentity(Provider.APPLE, "apple-id", "new-refresh-token"));

		mockMvc.perform(post("/api/v1/auth/social/apple")
						.contentType(MediaType.APPLICATION_JSON).content(REQUEST))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.signupRequired").value(false));

		// 공용 엔티티의 갱신 메서드로 변경한 토큰이 실제 DB에 암호화되어 저장되는지 확인한다.
		entityManager.flush();
		entityManager.clear();
		SocialAccount account = socialAccountRepository.findByProviderAndProviderUserId(
				Provider.APPLE, "apple-id").orElseThrow();
		assertThat(account.getRefreshTokenEnc()).isNotEqualTo("new-refresh-token");
		JWEObject encryptedToken = JWEObject.parse(account.getRefreshTokenEnc());
		encryptedToken.decrypt(new DirectDecrypter(Base64.getDecoder().decode(TEST_ENCRYPTION_KEY)));
		assertThat(encryptedToken.getPayload().toString()).isEqualTo("new-refresh-token");
	}

	@Test
	void invalidProviderTokenReturnsUnauthorized() throws Exception {
		when(socialTokenVerifier.verify(Provider.GOOGLE, "provider-token"))
				.thenThrow(new GeneralException(ErrorStatus.AUTH_INVALID_TOKEN));

		login().andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("AUTH_401"));
		assertThat(authSessionRepository.count()).isZero();
	}

	@Test
	void unsupportedProviderAndMissingTokenReturnBadRequest() throws Exception {
		mockMvc.perform(post("/api/v1/auth/social/unknown")
						.contentType(MediaType.APPLICATION_JSON).content(REQUEST))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("AUTH_400"));

		mockMvc.perform(post("/api/v1/auth/social/google")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"","deviceId":"test-device","platform":"IOS"}
								"""))
				.andExpect(status().isBadRequest());
	}

	// 소셜 인증 서버 대신 검증기를 모킹해 실제 키 없이 API와 DB를 확인한다.
	private org.springframework.test.web.servlet.ResultActions login() throws Exception {
		return mockMvc.perform(post("/api/v1/auth/social/google")
				.contentType(MediaType.APPLICATION_JSON).content(REQUEST));
	}
}