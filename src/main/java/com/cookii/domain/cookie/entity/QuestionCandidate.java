package com.cookii.domain.cookie.entity;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.cookii.domain.album.entity.AlbumRecord;
import com.cookii.domain.cookie.enums.QuestionType;
import com.cookii.domain.couple.entity.Couple;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// AI·추억 질문 후보. 뽑을 때 questions에 옮기고 삭제한다
@Entity
@Table(
		name = "question_candidates",
		indexes = {
				@Index(name = "ix_candidate_pick", columnList = "couple_id,type,id")
		})
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class QuestionCandidate {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "couple_id", nullable = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Couple couple;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 10)
	private QuestionType type;

	@Column(nullable = false, length = 200)
	private String content;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "source_record_id")
	@OnDelete(action = OnDeleteAction.CASCADE)
	private AlbumRecord sourceRecord;

	private Instant sourceCapturedAt;

	@Column(length = 100)
	private String sourceLabel;

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private Instant createdAt;
}
