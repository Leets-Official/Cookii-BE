package com.cookii.domain.auth.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cookii.domain.auth.entity.AuthSession;
import com.cookii.domain.user.entity.User;

import jakarta.persistence.LockModeType;

public interface AuthSessionRepository extends JpaRepository<AuthSession, String> {

	// 동시 로그인 시 같은 회원의 세션 변경을 직렬화한다.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from User u where u.id = :userId")
	Optional<User> lockUser(@Param("userId") Long userId);

	// 락을 통해 최신 세션을 조회한다.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<AuthSession> findByUser_Id(Long userId);
}