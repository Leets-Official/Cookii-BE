package com.cookii.domain.auth.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cookii.domain.auth.entity.SocialAccount;
import com.cookii.domain.auth.enums.SocialProvider;

public interface SocialAccountRepository extends JpaRepository<SocialAccount, Long> {

	// 제공자와 고유 회원 식별자로 연결된 계정을 조회한다.
	Optional<SocialAccount> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);
}