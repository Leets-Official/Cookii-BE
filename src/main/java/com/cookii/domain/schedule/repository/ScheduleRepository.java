package com.cookii.domain.schedule.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cookii.domain.couple.entity.CoupleMember;
import com.cookii.domain.schedule.entity.Schedule;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

	// 회원의 커플 구성원 정보를 커플과 함께 조회한다. 연결이 끊긴 커플은 제외한다
	@Query("""
			select m from CoupleMember m
			join fetch m.couple c
			where m.user.id = :userId
			and c.status = com.cookii.domain.couple.enums.CoupleStatus.ACTIVE
			""")
	Optional<CoupleMember> findMemberByUserId(@Param("userId") Long userId);

	// 같은 커플의 상대 구성원을 조회한다
	@Query("select m from CoupleMember m where m.couple.id = :coupleId and m.id <> :memberId")
	Optional<CoupleMember> findPartnerMember(@Param("coupleId") Long coupleId, @Param("memberId") Long memberId);

	// 해당 커플의 일정만 조회한다
	Optional<Schedule> findByIdAndCouple_Id(Long id, Long coupleId);
}
