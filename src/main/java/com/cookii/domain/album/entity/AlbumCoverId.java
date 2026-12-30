package com.cookii.domain.album.entity;

import java.io.Serializable;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

// AlbumCover의 복합 키
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class AlbumCoverId implements Serializable {

	private Long couple;

	private LocalDate recordDate;
}
