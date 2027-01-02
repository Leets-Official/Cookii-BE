-- V2: 기획 REC-01, REC-06, QST-03/04, CAL-09 스키마 반영
-- 전제: record_prompts 테이블은 이 스크립트 실행 전 비어 있어야 합니다.
-- 기존 행이 있다면 member_id와 seq_no를 먼저 채운 뒤 ALTER를 실행하세요.

-- ── 1. record_prompts: 받는 구성원(member_id) · 알림 순번(seq_no) ──
ALTER TABLE record_prompts
  ADD COLUMN member_id BIGINT NOT NULL COMMENT '받는 구성원' AFTER schedule_id,
  ADD COLUMN seq_no    INT    NOT NULL COMMENT '일정 안에서 몇 번째 알림인지' AFTER member_id,
  ADD UNIQUE KEY uk_prompt_target (schedule_id, member_id, seq_no),
  DROP INDEX uk_prompt_schedule,
  ADD CONSTRAINT fk_prompt_member FOREIGN KEY (member_id)
    REFERENCES couple_members (id) ON DELETE CASCADE;

-- ── 2. album_records: 함께 일정 이름 복사본(schedule_title) ──
ALTER TABLE album_records
  ADD COLUMN schedule_title VARCHAR(50) NULL COMMENT '찍은 시각의 함께 일정 이름(복사본)' AFTER record_date,
  MODIFY COLUMN place_name  VARCHAR(100) NULL COMMENT '함께 일정에 입력한 장소(복사본)';

-- ── 3. questions: 추억 질문 출처 날짜(source_record_date) ──
ALTER TABLE questions
  ADD COLUMN source_record_date DATE NULL COMMENT 'MEMORY만. 나온 기록의 날짜' AFTER source_record_id;

-- ── 4. couple_members: 내 화면의 구분 이름 ──
ALTER TABLE couple_members
  ADD COLUMN label_us      VARCHAR(20) NULL COMMENT '내 화면의 우리 이름. NULL이면 기본값',
  ADD COLUMN label_me      VARCHAR(20) NULL COMMENT '내 화면의 나 이름',
  ADD COLUMN label_partner VARCHAR(20) NULL COMMENT '내 화면의 연인 이름';

-- ── 5. question_candidates: AI·추억 질문 후보 ──
CREATE TABLE question_candidates (
  id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  couple_id          BIGINT       NOT NULL,
  type               VARCHAR(10)  NOT NULL COMMENT 'AI, MEMORY',
  content            VARCHAR(200) NOT NULL,
  source_record_id   BIGINT       NULL COMMENT 'MEMORY만',
  source_captured_at DATETIME(3)  NULL,
  source_label       VARCHAR(100) NULL,
  created_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_candidate_couple FOREIGN KEY (couple_id)
    REFERENCES couples (id) ON DELETE CASCADE,
  CONSTRAINT fk_candidate_record FOREIGN KEY (source_record_id)
    REFERENCES album_records (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='미리 만든 질문 후보';
