package com.cookii.domain.user.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import com.cookii.common.base.BaseEntity;
import com.cookii.domain.user.enums.Provider;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 소셜 로그인 계정
@Entity
@Table(
		name = "social_accounts",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_social_provider", columnNames = {"provider", "provider_user_id"}),
				@UniqueConstraint(name = "uk_social_user", columnNames = {"user_id"})
		})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class SocialAccount extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private User user;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private Provider provider;

	@Column(nullable = false, length = 255)
	private String providerUserId;

	@Column(length = 1024)
	private String refreshTokenEnc;

	// 소셜 연결 해제에 사용할 암호화된 토큰을 갱신한다.
	public void updateRefreshToken(String refreshTokenEnc) {
		this.refreshTokenEnc = refreshTokenEnc;
	}
}
