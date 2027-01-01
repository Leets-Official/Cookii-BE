package com.cookii.domain.schedule.entity;

import java.time.Instant;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import com.cookii.common.base.BaseEntity;
import com.cookii.domain.couple.entity.Couple;
import com.cookii.domain.couple.entity.CoupleMember;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 일정
@Entity
@Table(
		name = "schedules",
		check = @CheckConstraint(name = "ck_schedule_time",
				constraint = "end_at > start_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Schedule extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "couple_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Couple couple;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "owner_member_id")
	@OnDelete(action = OnDeleteAction.CASCADE)
	private CoupleMember ownerMember;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by_member_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private CoupleMember createdByMember;

	@Column(nullable = false, length = 50)
	private String title;

	@Column(nullable = false)
	private boolean allDay;

	@Column(nullable = false)
	private Instant startAt;

	@Column(nullable = false)
	private Instant endAt;

	@Column(length = 100)
	private String place;

	@Column(length = 500)
	private String memo;
}
