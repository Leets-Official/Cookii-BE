package com.cookii.domain.health.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cookii.common.response.ApiResponse;
import com.cookii.common.status.success.SuccessStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Health", description = "서버 상태 확인")
@RestController
public class HealthController {

	// 서버 동작 여부 확인
	@Operation(summary = "헬스 체크")
	@GetMapping("/api/health")
	public ResponseEntity<ApiResponse<Map<String, String>>> getHealth() {
		return ApiResponse.success(SuccessStatus.SUCCESS_200, Map.of("status", "UP"));
	}
}
