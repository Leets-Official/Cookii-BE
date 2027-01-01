package com.cookii;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import com.cookii.domain.cookie.entity.Cookie;
import com.cookii.domain.cookie.entity.Question;
import com.cookii.domain.cookie.enums.QuestionStatus;
import com.cookii.domain.cookie.enums.QuestionType;
import com.cookii.domain.couple.entity.Couple;

import jakarta.persistence.EntityManager;

// 실제 MySQL에서 Flyway 마이그레이션과 엔티티 매핑(validate)을 확인한다. Docker가 없으면 건너뛴다
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {"spring.flyway.enabled=true", "spring.jpa.hibernate.ddl-auto=validate"})
class MySqlEntityMappingTests extends EntityMappingTests {

	@Container
	@ServiceConnection
	static final MySQLContainer mysql = new MySQLContainer("mysql:8.0");

	@Autowired
	private EntityManager entityManager;

	// 아래 테스트는 MySQL 생성 컬럼(active_cookie_id) 제약이라 H2에서는 확인할 수 없다
	@Test
	void secondActiveQuestionFails() {
		Cookie cookie = saveCookie();
		saveQuestion(cookie, QuestionStatus.ACTIVE);

		assertThatThrownBy(() -> saveQuestion(cookie, QuestionStatus.ACTIVE))
				.hasStackTraceContaining("uk_question_active");
	}

	@Test
	void activeQuestionCoexistsWithDiscardedQuestions() {
		Cookie cookie = saveCookie();
		saveQuestion(cookie, QuestionStatus.DISCARDED);
		saveQuestion(cookie, QuestionStatus.DISCARDED);
		Question active = saveQuestion(cookie, QuestionStatus.ACTIVE);

		assertThat(active.getId()).isNotNull();
	}

	// 질문을 담을 커플과 쿠키를 저장한다
	private Cookie saveCookie() {
		Couple couple = Couple.builder().startedOn(LocalDate.of(2026, 1, 1)).build();
		entityManager.persist(couple);
		Cookie cookie = Cookie.builder().couple(couple).seqNo(1).build();
		entityManager.persist(cookie);
		return cookie;
	}

	// ID가 IDENTITY라 persist 시점에 바로 INSERT 된다
	private Question saveQuestion(Cookie cookie, QuestionStatus status) {
		Question question = Question.builder().cookie(cookie).type(QuestionType.DAILY).content("질문")
				.status(status).build();
		entityManager.persist(question);
		return question;
	}
}
