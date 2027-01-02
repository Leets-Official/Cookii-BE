package com.cookii.domain.schedule.dto.request;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.cookii.domain.schedule.enums.ScheduleOwner;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 시각은 한국 시간으로 받는다. 시간대가 붙은 값(Z 등)은 잘못 해석되지 않도록 거부한다
public record ScheduleCreateRequest(
		@Schema(description = "일정 이름", example = "크리스마스 데이트")
		@NotBlank(message = "일정 이름을 입력해주세요.")
		@Size(max = 20, message = "일정 이름은 최대 20자입니다.")
		String title,

		@Schema(description = "누구의 일정인지 (COUPLE: 우리, ME: 나, PARTNER: 연인)", example = "COUPLE")
		@NotNull(message = "누구의 일정인지 선택해주세요.")
		ScheduleOwner owner,

		@Schema(description = "하루 종일 여부", example = "false")
		@NotNull(message = "하루 종일 여부가 필요합니다.")
		Boolean allDay,

		@Schema(description = "날짜. 하루 종일일 때만 사용", example = "2027-12-25")
		LocalDate date,

		@Schema(description = "시작 시각(한국 시간, 5분 단위). 하루 종일이 아닐 때만 사용", example = "2027-12-25T15:00:00")
		@JsonFormat(lenient = OptBoolean.FALSE)
		LocalDateTime startAt,

		@Schema(description = "종료 시각(한국 시간, 5분 단위). 하루 종일이 아닐 때만 사용", example = "2027-12-25T17:00:00")
		@JsonFormat(lenient = OptBoolean.FALSE)
		LocalDateTime endAt,

		@Schema(description = "장소", example = "성수동")
		@Size(max = 30, message = "장소는 최대 30자입니다.")
		String place,

		@Schema(description = "메모", example = "케이크 픽업 5시")
		@Size(max = 200, message = "메모는 최대 200자입니다.")
		String memo
) {
}
