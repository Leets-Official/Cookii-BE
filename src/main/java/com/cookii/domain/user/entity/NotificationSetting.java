package com.cookii.domain.user.entity;

import java.time.Instant;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 알림 설정
@Entity
@Table(name = "notification_settings")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class NotificationSetting {

	@Id
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private User user;

	@Builder.Default
	@Column(nullable = false)
	private boolean recordPrompt = true;

	@Builder.Default
	@Column(nullable = false)
	private boolean cookieBake = true;

	@Builder.Default
	@Column(nullable = false)
	private boolean partnerAnswer = true;

	@Builder.Default
	@Column(nullable = false)
	private boolean partnerRecord = true;

	@Builder.Default
	@Column(nullable = false)
	private boolean schedule = true;

	@Builder.Default
	@Column(nullable = false)
	private boolean cookieThrow = true;

	@Builder.Default
	@Column(nullable = false)
	private boolean questionReminder = true;

	@LastModifiedDate
	@Column(nullable = false)
	private Instant updatedAt;
}
