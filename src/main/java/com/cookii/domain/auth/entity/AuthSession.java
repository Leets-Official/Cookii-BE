package com.cookii.domain.auth.entity;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import com.cookii.common.base.BaseCreatedEntity;
import com.cookii.domain.auth.enums.Platform;
import com.cookii.domain.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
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

// 로그인 세션(회원당 1개)
@Entity
@Table(
		name = "auth_sessions",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_session_user", columnNames = {"user_id"}),
				@UniqueConstraint(name = "uk_session_refresh", columnNames = {"refresh_token_hash"})
		})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class AuthSession extends BaseCreatedEntity {

	@Id
	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(length = 36)
	private String id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private User user;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(nullable = false, length = 64)
	private String refreshTokenHash;

	@Column(nullable = false, length = 100)
	private String deviceId;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private Platform platform;

	@Column(length = 255)
	private String pushToken;

	@Column(nullable = false)
	private Instant expiresAt;
}
