-- Cookii schema (MySQL 8.0 / InnoDB / utf8mb4)
-- 시각(*_at)은 UTC, 날짜(*_on, *_date)는 Asia/Seoul 기준입니다.
-- 조회용 일반 인덱스는 개발 완료 후 별도 마이그레이션으로 추가합니다.
SET NAMES utf8mb4;

-- ───────── 계정 · 커플 ─────────
CREATE TABLE users (
  id                  BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name                VARCHAR(20)  NULL COMMENT '이름 또는 애칭. 온보딩 전 NULL',
  birth_date          DATE         NULL COMMENT '생일',
  character_code      VARCHAR(30)  NULL COMMENT '캐릭터 코드',
  draft_started_on    DATE         NULL COMMENT '연결 전에 입력한 만나기 시작한 날',
  ai_question_enabled BOOLEAN      NOT NULL DEFAULT FALSE COMMENT 'AI 질문 설정',
  created_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='회원';

CREATE TABLE social_accounts (
  id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id           BIGINT       NOT NULL,
  provider          VARCHAR(10)  NOT NULL COMMENT 'KAKAO, GOOGLE, APPLE',
  provider_user_id  VARCHAR(255) NOT NULL COMMENT '소셜 서비스의 회원 식별자',
  refresh_token_enc VARCHAR(1024) NULL COMMENT '탈퇴 시 소셜 연결 해제용. 암호화 저장',
  created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_social_provider (provider, provider_user_id),
  UNIQUE KEY uk_social_user (user_id),
  CONSTRAINT fk_social_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='소셜 로그인 계정';

CREATE TABLE term_agreements (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT      NOT NULL,
  term_type  VARCHAR(20) NOT NULL COMMENT 'SERVICE, PRIVACY, AI_QUESTION',
  version    VARCHAR(20) NOT NULL COMMENT '약관 버전',
  agreed     BOOLEAN     NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '동의 또는 철회 시각',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_term_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='약관 동의 이력';

CREATE TABLE auth_sessions (
  id                 CHAR(36)     NOT NULL PRIMARY KEY COMMENT '액세스 토큰의 sid',
  user_id            BIGINT       NOT NULL,
  refresh_token_hash CHAR(64)     NOT NULL,
  device_id          VARCHAR(100) NOT NULL,
  platform           VARCHAR(10)  NOT NULL COMMENT 'IOS, ANDROID',
  push_token         VARCHAR(255) NULL COMMENT 'FCM 토큰',
  expires_at         DATETIME(3)  NOT NULL,
  created_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_session_user (user_id),
  UNIQUE KEY uk_session_refresh (refresh_token_hash),
  CONSTRAINT fk_session_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='로그인 세션(회원당 1개)';

CREATE TABLE notification_settings (
  user_id           BIGINT      NOT NULL PRIMARY KEY,
  record_prompt     BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '기록 알림',
  cookie_bake       BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '쿠키 굽기',
  partner_answer    BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '연인의 답변',
  partner_record    BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '연인의 기록',
  schedule          BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '일정',
  cookie_throw      BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '쿠키 던지기',
  question_reminder BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '질문 다시 알림',
  updated_at        DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_setting_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='알림 설정';

CREATE TABLE connect_codes (
  user_id    BIGINT      NOT NULL PRIMARY KEY,
  code       CHAR(6)     NOT NULL COMMENT '숫자 6자리',
  purpose    VARCHAR(10) NOT NULL COMMENT 'INVITE, RESTORE',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_connect_code (code),
  CONSTRAINT fk_code_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='커플 코드(초대·복구)';

CREATE TABLE couples (
  id           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  status       VARCHAR(10) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE, SUSPENDED',
  started_on   DATE        NOT NULL COMMENT '만난 날(1일째)',
  connected_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  suspended_at DATETIME(3) NULL COMMENT '연결을 끊은 시각',
  purge_at     DATETIME(3) NULL COMMENT '영구 삭제 예정 시각(끊은 뒤 30일)',
  updated_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='커플';

CREATE TABLE couple_members (
  id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  couple_id   BIGINT      NOT NULL,
  slot        TINYINT     NOT NULL COMMENT '1 또는 2. 커플당 2명 보장',
  user_id     BIGINT      NULL COMMENT '연결을 끊고 탈퇴하면 NULL',
  restore_key CHAR(64)    NULL COMMENT 'HMAC(provider:provider_user_id). 끊은 사람 본인 확인용',
  joined_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  left_at     DATETIME(3) NULL,
  UNIQUE KEY uk_member_slot (couple_id, slot),
  UNIQUE KEY uk_member_user (user_id),
  CONSTRAINT ck_member_slot CHECK (slot IN (1, 2)),
  CONSTRAINT fk_member_couple FOREIGN KEY (couple_id) REFERENCES couples (id) ON DELETE CASCADE,
  CONSTRAINT fk_member_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='커플 구성원(콘텐츠 작성자)';

-- ───────── 일정 · 기록 ─────────
CREATE TABLE schedules (
  id                   BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  couple_id            BIGINT       NOT NULL,
  owner_member_id      BIGINT       NULL COMMENT 'NULL이면 우리, 값이 있으면 그 사람의 일정',
  created_by_member_id BIGINT       NOT NULL,
  title                VARCHAR(50)  NOT NULL COMMENT '일정 이름',
  all_day              BOOLEAN      NOT NULL DEFAULT FALSE,
  start_at             DATETIME(3)  NOT NULL COMMENT '하루 종일이면 그날 0시(KST)',
  end_at               DATETIME(3)  NOT NULL COMMENT '하루 종일이면 다음 날 0시(KST)',
  place                VARCHAR(100) NULL,
  memo                 VARCHAR(500) NULL,
  created_at           DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at           DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT ck_schedule_time CHECK (end_at > start_at),
  CONSTRAINT fk_schedule_couple FOREIGN KEY (couple_id) REFERENCES couples (id) ON DELETE CASCADE,
  CONSTRAINT fk_schedule_owner FOREIGN KEY (owner_member_id) REFERENCES couple_members (id) ON DELETE CASCADE,
  CONSTRAINT fk_schedule_creator FOREIGN KEY (created_by_member_id) REFERENCES couple_members (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='일정';

CREATE TABLE record_prompts (
  id           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  couple_id    BIGINT      NOT NULL,
  schedule_id  BIGINT      NULL COMMENT '일정이 지워지면 NULL',
  status       VARCHAR(10) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, SENT, CANCELED',
  scheduled_at DATETIME(3) NOT NULL COMMENT '일정 시간 안에서 랜덤으로 정한 발송 시각',
  expires_at   DATETIME(3) NOT NULL COMMENT '발송 후 5분',
  UNIQUE KEY uk_prompt_schedule (schedule_id),
  CONSTRAINT fk_prompt_couple FOREIGN KEY (couple_id) REFERENCES couples (id) ON DELETE CASCADE,
  CONSTRAINT fk_prompt_schedule FOREIGN KEY (schedule_id) REFERENCES schedules (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='기록 알림 예약';

CREATE TABLE album_records (
  id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  couple_id         BIGINT       NOT NULL,
  member_id         BIGINT       NOT NULL COMMENT '남긴 사람',
  prompt_id         BIGINT       NULL COMMENT '기록 알림으로 들어온 경우',
  client_request_id CHAR(36)     NOT NULL COMMENT '재시도 중복 방지',
  source            VARCHAR(10)  NOT NULL COMMENT 'CAMERA, GALLERY',
  media_type        VARCHAR(10)  NOT NULL COMMENT 'PHOTO, VIDEO',
  object_key        VARCHAR(255) NOT NULL COMMENT '원본 저장 경로',
  thumbnail_key     VARCHAR(255) NULL COMMENT '썸네일 생성 전 NULL',
  duration_ms       INT          NULL COMMENT '영상만. 최대 30000',
  record_date       DATE         NOT NULL COMMENT '앨범 날짜',
  captured_at       DATETIME(3)  NULL COMMENT '촬영 시각. 갤러리 사진에 정보가 없으면 NULL',
  place_name        VARCHAR(100) NULL COMMENT '동네 이름. 좌표는 저장하지 않음',
  created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_record_request (member_id, client_request_id),
  CONSTRAINT ck_record_media CHECK (
    (media_type = 'PHOTO' AND duration_ms IS NULL) OR
    (media_type = 'VIDEO' AND duration_ms IS NOT NULL AND duration_ms BETWEEN 1 AND 30000)),
  CONSTRAINT fk_record_couple FOREIGN KEY (couple_id) REFERENCES couples (id) ON DELETE CASCADE,
  CONSTRAINT fk_record_member FOREIGN KEY (member_id) REFERENCES couple_members (id) ON DELETE CASCADE,
  CONSTRAINT fk_record_prompt FOREIGN KEY (prompt_id) REFERENCES record_prompts (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='사진·영상 기록';

CREATE TABLE record_comments (
  id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  record_id  BIGINT       NOT NULL,
  member_id  BIGINT       NOT NULL,
  content    VARCHAR(100) NOT NULL COMMENT '한마디',
  created_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_comment_member (record_id, member_id),
  CONSTRAINT fk_comment_record FOREIGN KEY (record_id) REFERENCES album_records (id) ON DELETE CASCADE,
  CONSTRAINT fk_comment_member FOREIGN KEY (member_id) REFERENCES couple_members (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='기록 한마디(1인 1개)';

CREATE TABLE album_covers (
  couple_id   BIGINT      NOT NULL,
  record_date DATE        NOT NULL,
  record_id   BIGINT      NOT NULL,
  updated_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (couple_id, record_date),
  CONSTRAINT fk_cover_couple FOREIGN KEY (couple_id) REFERENCES couples (id) ON DELETE CASCADE,
  CONSTRAINT fk_cover_record FOREIGN KEY (record_id) REFERENCES album_records (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='날짜별 대표 사진';

-- ───────── 쿠키 · 질문 ─────────
CREATE TABLE question_templates (
  id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  content    VARCHAR(200) NOT NULL,
  active     BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='오늘의 쿠키 질문 은행';

CREATE TABLE cookies (
  id           BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  couple_id    BIGINT      NOT NULL,
  seq_no       INT         NOT NULL COMMENT 'N번째 질문',
  status       VARCHAR(10) NOT NULL DEFAULT 'BAKING' COMMENT 'BAKING, OPENED, COMPLETED',
  opened_on    DATE        NULL COMMENT '둘 다 구워 질문이 열린 날',
  completed_at DATETIME(3) NULL COMMENT '둘 다 답한 시각',
  created_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_cookie_seq (couple_id, seq_no),
  UNIQUE KEY uk_cookie_day (couple_id, opened_on),
  CONSTRAINT fk_cookie_couple FOREIGN KEY (couple_id) REFERENCES couples (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='쿠키(하루 1개)';

CREATE TABLE cookie_bakes (
  cookie_id BIGINT      NOT NULL,
  member_id BIGINT      NOT NULL,
  baked_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (cookie_id, member_id),
  CONSTRAINT fk_bake_cookie FOREIGN KEY (cookie_id) REFERENCES cookies (id) ON DELETE CASCADE,
  CONSTRAINT fk_bake_member FOREIGN KEY (member_id) REFERENCES couple_members (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='쿠키 굽기';

CREATE TABLE questions (
  id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  cookie_id          BIGINT       NOT NULL,
  type               VARCHAR(10)  NOT NULL COMMENT 'DAILY, AI, MEMORY',
  content            VARCHAR(200) NOT NULL COMMENT '질문 문구',
  status             VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE, DISCARDED(다시 굽기)',
  template_id        BIGINT       NULL COMMENT 'DAILY만',
  source_record_id   BIGINT       NULL COMMENT 'MEMORY만. 사진이 지워지면 NULL',
  source_captured_at DATETIME(3)  NULL COMMENT 'MEMORY 화면의 촬영 시각',
  source_label       VARCHAR(100) NULL COMMENT 'MEMORY 화면의 일정 이름 또는 장소',
  created_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  active_cookie_id   BIGINT GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN cookie_id END) VIRTUAL COMMENT '쿠키당 유효 질문 1개 보장',
  UNIQUE KEY uk_question_active (active_cookie_id),
  CONSTRAINT fk_question_cookie FOREIGN KEY (cookie_id) REFERENCES cookies (id) ON DELETE CASCADE,
  CONSTRAINT fk_question_template FOREIGN KEY (template_id) REFERENCES question_templates (id),
  CONSTRAINT fk_question_record FOREIGN KEY (source_record_id) REFERENCES album_records (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='질문';

CREATE TABLE answers (
  id          BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT       NOT NULL,
  member_id   BIGINT       NOT NULL,
  content     VARCHAR(150) NOT NULL,
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  UNIQUE KEY uk_answer_member (question_id, member_id),
  CONSTRAINT fk_answer_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
  CONSTRAINT fk_answer_member FOREIGN KEY (member_id) REFERENCES couple_members (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='답변';

CREATE TABLE cookie_throws (
  id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  cookie_id        BIGINT      NOT NULL,
  sender_member_id BIGINT      NOT NULL,
  reason           VARCHAR(10) NOT NULL COMMENT 'BAKE(같이 굽자), ANSWER(답해 줘)',
  created_at       DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at       DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_throw_cookie FOREIGN KEY (cookie_id) REFERENCES cookies (id) ON DELETE CASCADE,
  CONSTRAINT fk_throw_member FOREIGN KEY (sender_member_id) REFERENCES couple_members (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='쿠키 던지기';

-- ───────── 알림 ─────────
CREATE TABLE notifications (
  id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT      NOT NULL COMMENT '이 목록을 보는 사람',
  actor       VARCHAR(10) NOT NULL COMMENT 'ME, PARTNER, SYSTEM',
  type        VARCHAR(30) NOT NULL COMMENT '알림 종류',
  subject     VARCHAR(50) NULL COMMENT '일정 이름처럼 문구에 들어갈 값',
  target_type VARCHAR(10) NULL COMMENT 'HOME, COOKIE, RECORD, SCHEDULE. 이동할 곳이 없으면 NULL',
  target_id   BIGINT      NULL,
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='알림 목록(30일 보관)';
