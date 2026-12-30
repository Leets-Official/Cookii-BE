package com.cookii.common.exception;

import com.cookii.common.status.BaseStatus;

import lombok.Getter;

@Getter
public class GeneralException extends RuntimeException {

	private final BaseStatus errorStatus;

	// 에러 상태의 메시지를 예외 메시지로 사용한다
	public GeneralException(BaseStatus errorStatus) {
		super(errorStatus.getMessage());
		this.errorStatus = errorStatus;
	}
}
