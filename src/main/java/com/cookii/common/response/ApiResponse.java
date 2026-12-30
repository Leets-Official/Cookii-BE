package com.cookii.common.response;

import org.springframework.http.ResponseEntity;

import com.cookii.common.status.BaseStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"isSuccess", "code", "message", "data"})
public class ApiResponse<T> {

	@Getter(AccessLevel.NONE)
	@JsonProperty("isSuccess")
	private boolean isSuccess;

	private String code;

	private String message;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private T data;

	// Lombok getter를 쓰면 "success"가 중복 직렬화되어 직접 선언한다
	@JsonProperty("isSuccess")
	public boolean isSuccess() {
		return isSuccess;
	}

	// 데이터 없는 성공 응답
	public static <T> ResponseEntity<ApiResponse<T>> success(BaseStatus status) {
		return success(status, null);
	}

	// 데이터를 담은 성공 응답
	public static <T> ResponseEntity<ApiResponse<T>> success(BaseStatus status, T data) {
		return ResponseEntity.status(status.getHttpStatus())
				.body(new ApiResponse<>(true, status.getCode(), status.getMessage(), data));
	}

	// 상태의 기본 메시지를 쓰는 실패 응답
	public static <T> ResponseEntity<ApiResponse<T>> error(BaseStatus status) {
		return error(status, status.getMessage());
	}

	// 메시지를 직접 지정하는 실패 응답
	public static <T> ResponseEntity<ApiResponse<T>> error(BaseStatus status, String message) {
		return ResponseEntity.status(status.getHttpStatus())
				.body(new ApiResponse<>(false, status.getCode(), message, null));
	}
}
