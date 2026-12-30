package com.cookii.common.status.success;

import org.springframework.http.HttpStatus;

import com.cookii.common.status.BaseStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SuccessStatus implements BaseStatus {

	SUCCESS_200("COOKII_200", HttpStatus.OK, "요청에 성공했습니다."),
	SUCCESS_201("COOKII_201", HttpStatus.CREATED, "생성에 성공했습니다."),
	SUCCESS_204("COOKII_204", HttpStatus.NO_CONTENT, "요청에 성공했으며 반환할 내용이 없습니다.");

	private final String code;
	private final HttpStatus httpStatus;
	private final String message;
}
