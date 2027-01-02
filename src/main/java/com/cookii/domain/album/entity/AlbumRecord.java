package com.cookii.domain.album.entity;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import com.cookii.common.base.BaseEntity;
import com.cookii.domain.album.enums.MediaType;
import com.cookii.domain.album.enums.RecordSource;
import com.cookii.domain.couple.entity.Couple;
import com.cookii.domain.couple.entity.CoupleMember;

import jakarta.persistence.CheckConstraint;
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

// 사진·영상 기록
@Entity
@Table(
		name = "album_records",
		uniqueConstraints = {
				@UniqueConstraint(name = "uk_record_request", columnNames = {"member_id", "client_request_id"})
		},
		check = @CheckConstraint(name = "ck_record_media",
				constraint = "(media_type = 'PHOTO' AND duration_ms IS NULL) OR (media_type = 'VIDEO' AND duration_ms IS NOT NULL AND duration_ms BETWEEN 1 AND 30000)"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class AlbumRecord extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "couple_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Couple couple;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "member_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private CoupleMember member;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "prompt_id")
	@OnDelete(action = OnDeleteAction.SET_NULL)
	private RecordPrompt prompt;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(nullable = false, length = 36)
	private String clientRequestId;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private RecordSource source;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private MediaType mediaType;

	@Column(nullable = false, length = 255)
	private String objectKey;

	@Column(length = 255)
	private String thumbnailKey;

	private Integer durationMs;

	@Column(nullable = false)
	private LocalDate recordDate;

	@Column(length = 50)
	private String scheduleTitle;

	private Instant capturedAt;

	@Column(length = 100)
	private String placeName;
}
