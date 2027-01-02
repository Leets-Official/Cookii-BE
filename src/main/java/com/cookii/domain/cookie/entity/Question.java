package com.cookii.domain.cookie.entity;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import com.cookii.common.base.BaseEntity;
import com.cookii.domain.album.entity.AlbumRecord;
import com.cookii.domain.cookie.enums.QuestionStatus;
import com.cookii.domain.cookie.enums.QuestionType;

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

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 질문. 쿠키당 유효 질문 1개는 DB 생성 컬럼(active_cookie_id)이 보장한다
@Entity
@Table(name = "questions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Question extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cookie_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Cookie cookie;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private QuestionType type;

	@Column(nullable = false, length = 200)
	private String content;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Builder.Default
	@Column(nullable = false, length = 10)
	private QuestionStatus status = QuestionStatus.ACTIVE;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "template_id")
	private QuestionTemplate template;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "source_record_id")
	@OnDelete(action = OnDeleteAction.SET_NULL)
	private AlbumRecord sourceRecord;

	private LocalDate sourceRecordDate;

	private Instant sourceCapturedAt;

	@Column(length = 100)
	private String sourceLabel;
}
