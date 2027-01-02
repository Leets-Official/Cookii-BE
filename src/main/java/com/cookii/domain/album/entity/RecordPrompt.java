package com.cookii.domain.album.entity;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import com.cookii.domain.album.enums.PromptStatus;
import com.cookii.domain.couple.entity.Couple;
import com.cookii.domain.couple.entity.CoupleMember;
import com.cookii.domain.schedule.entity.Schedule;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 기록 알림 예약
@Entity
@Table(
		name = "record_prompts",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_prompt_target", columnNames = {"schedule_id", "member_id", "seq_no"})
		})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class RecordPrompt {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "couple_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Couple couple;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "schedule_id")
	@OnDelete(action = OnDeleteAction.SET_NULL)
	private Schedule schedule;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "member_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private CoupleMember member;

	@Column(nullable = false)
	private int seqNo;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Builder.Default
	@Column(nullable = false, length = 10)
	private PromptStatus status = PromptStatus.PENDING;

	@Column(nullable = false)
	private Instant scheduledAt;

	@Column(nullable = false)
	private Instant expiresAt;
}
