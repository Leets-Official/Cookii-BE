package com.cookii.domain.couple.entity;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.cookii.domain.user.entity.User;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 커플 구성원(콘텐츠 작성자)
@Entity
@Table(
		name = "couple_members",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_member_slot", columnNames = {"couple_id", "slot"}),
				@UniqueConstraint(name = "uk_member_user", columnNames = {"user_id"})
		},
		check = @CheckConstraint(name = "ck_member_slot",
				constraint = "slot IN (1, 2)"))
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class CoupleMember {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "couple_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Couple couple;

	@JdbcTypeCode(SqlTypes.TINYINT)
	@Column(nullable = false)
	private int slot;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	@OnDelete(action = OnDeleteAction.SET_NULL)
	private User user;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(length = 64)
	private String restoreKey;

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private Instant joinedAt;

	private Instant leftAt;

	@Column(length = 20)
	private String labelUs;

	@Column(length = 20)
	private String labelMe;

	@Column(length = 20)
	private String labelPartner;
}
