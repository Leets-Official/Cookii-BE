package com.cookii.domain.schedule.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.cookii.domain.schedule.enums.ScheduleOwner;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;

// 일정 상세. 값이 없는 항목은 응답에서 뺀다
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ScheduleDetailResponse(
		Long scheduleId,

		String title,

		@Schema(description = "누구의 일정인지. 조회하는 사람 기준")
		ScheduleOwner owner,

		boolean allDay,

		@Schema(description = "날짜. 하루 종일일 때만 있음", example = "2027-12-25")
		LocalDate date,

		@Schema(description = "시작 시각(한국 시간). 하루 종일이 아닐 때만 있음", example = "2027-12-25T15:00:00")
		LocalDateTime startAt,

		@Schema(description = "종료 시각(한국 시간). 하루 종일이 아닐 때만 있음", example = "2027-12-25T17:00:00")
		LocalDateTime endAt,

		String place,

		String memo
) {
}
