package com.cookii.common.base;

import java.time.Instant;

import org.springframework.data.annotation.LastModifiedDate;

import com.cookii.common.base.BaseCreatedEntity;
import com.cookii.common.base.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import lombok.Getter;

// 생성·수정 시각을 모두 갖는 엔티티의 공통 부모
@Getter
@MappedSuperclass
public abstract class BaseEntity extends BaseCreatedEntity {

	@LastModifiedDate
	@Column(nullable = false)
	private Instant updatedAt;
}
