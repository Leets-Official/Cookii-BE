package com.cookii;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.cookii.domain.couple.repository.ConnectCodeAttemptRepository;

// 커플 코드 시도 제한을 실제 Redis에서 확인한다. Docker가 없으면 건너뛴다
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class ConnectCodeAttemptTests {

	@Container
	@ServiceConnection(name = "redis")
	static final GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

	@Autowired
	private ConnectCodeAttemptRepository attemptRepository;

	@Autowired
	private StringRedisTemplate redisTemplate;

	@Test
	void lockAfterFiveAttempts() {
		for (int i = 0; i < 5; i++) {
			assertThat(attemptRepository.tryAttempt(1L)).isTrue();
		}
		assertThat(attemptRepository.tryAttempt(1L)).isFalse();
		assertThat(redisTemplate.getExpire("connect-code:attempt:1", TimeUnit.SECONDS)).isBetween(590L, 600L);
		// 다른 회원에게는 영향이 없다
		assertThat(attemptRepository.tryAttempt(2L)).isTrue();
	}

	@Test
	void resetClearsAttempts() {
		for (int i = 0; i < 6; i++) {
			attemptRepository.tryAttempt(3L);
		}
		attemptRepository.reset(3L);
		assertThat(attemptRepository.tryAttempt(3L)).isTrue();
	}

	@Test
	void lockedAttemptDoesNotExtendLock() {
		for (int i = 0; i < 5; i++) {
			attemptRepository.tryAttempt(4L);
		}
		redisTemplate.expire("connect-code:attempt:4", 30, TimeUnit.SECONDS);
		assertThat(attemptRepository.tryAttempt(4L)).isFalse();
		assertThat(redisTemplate.getExpire("connect-code:attempt:4", TimeUnit.SECONDS)).isLessThanOrEqualTo(30L);
	}
}
