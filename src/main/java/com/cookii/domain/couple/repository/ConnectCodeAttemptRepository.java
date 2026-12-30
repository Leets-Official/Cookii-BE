package com.cookii.domain.couple.repository;

import java.time.Duration;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

// 커플 코드 입력 시도 횟수를 Redis에 저장한다. 5번 실패하면 10분 동안 잠긴다
@Repository
public class ConnectCodeAttemptRepository {

	private static final int MAX_ATTEMPTS = 5;
	private static final Duration LOCK_DURATION = Duration.ofMinutes(10);
	private static final String KEY_PREFIX = "connect-code:attempt:";

	// 증가와 만료 설정을 한 번에 처리한다. 잠긴 뒤의 시도는 잠금 시간을 늘리지 않는다
	private static final RedisScript<Long> INCREASE_SCRIPT = new DefaultRedisScript<>("""
			local count = redis.call('INCR', KEYS[1])
			if count <= tonumber(ARGV[1]) then
				redis.call('PEXPIRE', KEYS[1], ARGV[2])
			end
			return count
			""", Long.class);

	private final StringRedisTemplate redisTemplate;

	public ConnectCodeAttemptRepository(StringRedisTemplate redisTemplate) {
		this.redisTemplate = redisTemplate;
	}

	// 코드를 확인하기 전에 호출한다. false면 잠긴 상태다. 먼저 세기 때문에 동시 요청도 5번을 넘지 못한다
	public boolean tryAttempt(Long userId) {
		Long count = redisTemplate.execute(INCREASE_SCRIPT, List.of(KEY_PREFIX + userId),
				String.valueOf(MAX_ATTEMPTS), String.valueOf(LOCK_DURATION.toMillis()));
		return count <= MAX_ATTEMPTS;
	}

	// 코드 입력에 성공하면 횟수를 초기화한다
	public void reset(Long userId) {
		redisTemplate.delete(KEY_PREFIX + userId);
	}
}
