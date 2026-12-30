package com.cookii.domain.cookie.entity;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

// CookieBake의 복합 키
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class CookieBakeId implements Serializable {

	private Long cookie;

	private Long member;
}
