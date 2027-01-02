package com.cookii;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.cookii.domain.album.entity.AlbumCover;
import com.cookii.domain.album.entity.AlbumCoverId;
import com.cookii.domain.album.entity.AlbumRecord;
import com.cookii.domain.album.entity.RecordComment;
import com.cookii.domain.album.entity.RecordPrompt;
import com.cookii.domain.album.enums.MediaType;
import com.cookii.domain.album.enums.RecordSource;
import com.cookii.domain.auth.entity.AuthSession;
import com.cookii.domain.auth.enums.Platform;
import com.cookii.domain.cookie.entity.Answer;
import com.cookii.domain.cookie.entity.Cookie;
import com.cookii.domain.cookie.entity.CookieBake;
import com.cookii.domain.cookie.entity.CookieBakeId;
import com.cookii.domain.cookie.entity.CookieThrow;
import com.cookii.domain.cookie.entity.Question;
import com.cookii.domain.cookie.entity.QuestionTemplate;
import com.cookii.domain.cookie.enums.QuestionType;
import com.cookii.domain.cookie.enums.ThrowReason;
import com.cookii.domain.couple.entity.ConnectCode;
import com.cookii.domain.couple.entity.Couple;
import com.cookii.domain.couple.entity.CoupleMember;
import com.cookii.domain.couple.enums.CodePurpose;
import com.cookii.domain.notification.entity.Notification;
import com.cookii.domain.notification.enums.NotificationActor;
import com.cookii.domain.schedule.entity.Schedule;
import com.cookii.domain.user.entity.NotificationSetting;
import com.cookii.domain.user.entity.SocialAccount;
import com.cookii.domain.user.entity.TermAgreement;
import com.cookii.domain.user.entity.User;
import com.cookii.domain.user.enums.Provider;
import com.cookii.domain.user.enums.TermType;

import jakarta.persistence.EntityManager;

// 모든 엔티티의 저장·조회와 DB 삭제 규칙을 확인한다
@SpringBootTest
@Transactional
class EntityMappingTests {

	@Autowired
	private EntityManager entityManager;

	@Test
	void saveAndFindAllEntities() {
		Instant now = Instant.parse("2026-01-01T15:30:00Z");
		LocalDate today = LocalDate.of(2026, 1, 2);

		User user = save(User.builder().name("쿠키").birthDate(today).build());
		SocialAccount account = save(SocialAccount.builder().user(user).provider(Provider.KAKAO).providerUserId("1").build());
		TermAgreement term = save(TermAgreement.builder().user(user).termType(TermType.AI_QUESTION).version("1").agreed(true).build());
		AuthSession session = save(AuthSession.builder().id(UUID.randomUUID().toString()).user(user)
				.refreshTokenHash("a".repeat(64)).deviceId("device").platform(Platform.IOS).expiresAt(now).build());
		NotificationSetting setting = save(NotificationSetting.builder().user(user).build());
		ConnectCode code = save(ConnectCode.builder().user(user).code("123456").purpose(CodePurpose.INVITE).build());
		Couple couple = save(Couple.builder().startedOn(today).build());
		CoupleMember member = save(CoupleMember.builder().couple(couple).slot(1).user(user).build());
		Schedule schedule = save(Schedule.builder().couple(couple).createdByMember(member).title("데이트")
				.startAt(now).endAt(now.plusSeconds(3600)).build());
		RecordPrompt prompt = save(RecordPrompt.builder().couple(couple).schedule(schedule).member(member).seqNo(1).scheduledAt(now)
				.expiresAt(now.plusSeconds(300)).build());
		AlbumRecord albumRecord = save(AlbumRecord.builder().couple(couple).member(member).prompt(prompt)
				.clientRequestId(UUID.randomUUID().toString()).source(RecordSource.CAMERA).mediaType(MediaType.PHOTO)
				.objectKey("key").recordDate(today).build());
		RecordComment comment = save(RecordComment.builder().record(albumRecord).member(member).content("좋아").build());
		save(AlbumCover.builder().couple(couple).recordDate(today).record(albumRecord).build());
		QuestionTemplate template = save(QuestionTemplate.builder().content("질문").build());
		Cookie cookie = save(Cookie.builder().couple(couple).seqNo(1).openedOn(today).build());
		save(CookieBake.builder().cookie(cookie).member(member).build());
		Question question = save(Question.builder().cookie(cookie).type(QuestionType.DAILY).content("질문")
				.template(template).sourceRecord(albumRecord).build());
		Answer answer = save(Answer.builder().question(question).member(member).content("답변").build());
		CookieThrow cookieThrow = save(CookieThrow.builder().cookie(cookie).senderMember(member).reason(ThrowReason.BAKE).build());
		Notification notification = save(Notification.builder().user(user).actor(NotificationActor.SYSTEM).type("TEST").build());

		entityManager.flush();
		entityManager.clear();

		// JVM 시간대와 상관없이 시각은 UTC, 날짜는 그대로 저장된다
		Object[] raw = (Object[]) entityManager.createNativeQuery(
				"select cast(start_at as char(30)), cast(end_at as char(30)) from schedules where id = " + schedule.getId())
				.getSingleResult();
		assertThat((String) raw[0]).startsWith("2026-01-01 15:30:00");
		assertThat(find(User.class, user.getId()).getBirthDate()).isEqualTo(today);
		assertThat(find(SocialAccount.class, account.getId()).getCreatedAt()).isNotNull();
		assertThat(find(TermAgreement.class, term.getId()).getTermType()).isEqualTo(TermType.AI_QUESTION);
		assertThat(find(AuthSession.class, session.getId()).getExpiresAt()).isEqualTo(now);
		assertThat(find(NotificationSetting.class, setting.getUserId()).isQuestionReminder()).isTrue();
		assertThat(find(ConnectCode.class, code.getUserId()).getCode()).isEqualTo("123456");
		assertThat(find(CoupleMember.class, member.getId()).getSlot()).isEqualTo(1);
		assertThat(find(Schedule.class, schedule.getId()).getStartAt()).isEqualTo(now);
		assertThat(find(RecordPrompt.class, prompt.getId()).getScheduledAt()).isEqualTo(now);
		assertThat(find(RecordComment.class, comment.getId()).getUpdatedAt()).isNotNull();
		assertThat(find(AlbumCover.class, new AlbumCoverId(couple.getId(), today))).isNotNull();
		assertThat(find(CookieBake.class, new CookieBakeId(cookie.getId(), member.getId())).getBakedAt()).isNotNull();
		assertThat(find(Answer.class, answer.getId()).getContent()).isEqualTo("답변");
		assertThat(find(CookieThrow.class, cookieThrow.getId()).getReason()).isEqualTo(ThrowReason.BAKE);
		assertThat(find(Notification.class, notification.getId()).getTargetType()).isNull();

		// 회원을 지우면 구성원은 남고(SET NULL), 개인 데이터는 함께 지워진다(CASCADE)
		entityManager.clear();
		entityManager.remove(find(User.class, user.getId()));
		entityManager.flush();
		entityManager.clear();
		assertThat(find(CoupleMember.class, member.getId()).getUser()).isNull();
		assertThat(find(SocialAccount.class, account.getId())).isNull();

		// 커플을 지우면 커플 콘텐츠가 모두 지워진다
		entityManager.clear();
		entityManager.remove(find(Couple.class, couple.getId()));
		entityManager.flush();
		entityManager.clear();
		assertThat(find(AlbumRecord.class, albumRecord.getId())).isNull();
		assertThat(find(Question.class, question.getId())).isNull();
	}

	// 저장 후 같은 객체를 돌려준다
	private <T> T save(T entity) {
		entityManager.persist(entity);
		return entity;
	}

	private <T> T find(Class<T> type, Object id) {
		return entityManager.find(type, id);
	}
}
