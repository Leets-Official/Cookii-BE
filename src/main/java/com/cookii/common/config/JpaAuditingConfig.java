package com.cookii.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

// BaseEntity의 생성·수정 시각 자동 기록
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
