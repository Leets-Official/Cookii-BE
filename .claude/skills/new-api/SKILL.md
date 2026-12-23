---
name: new-api
description: Cookii-BE에 새 API나 도메인을 추가할 때의 작업 순서와 점검 항목.
---

# 새 API 추가

대상 위치: `src/main/java/com/cookii/domain/<도메인>/`

1. `entity`, `enums` — 필요한 경우만. 상태 변경은 의미 있는 메서드로.
2. `repository` — `JpaRepository`. 복잡한 쿼리만 QueryDSL(의존성이 없으면 추가 전에 사용자에게 알린다).
3. `dto/request`, `dto/response` — `record`, 파일당 하나, 요청에는 검증 어노테이션.
4. `converter` — 엔티티 ↔ DTO 변환.
5. `service` — Query/Command 분리, `/** */` 주석, `@Transactional`.
6. `controller` — Service 하나만 주입, `@Valid`, `ApiResponse.success(...)` 반환.
7. `SuccessStatus`, `ErrorStatus`에 필요한 항목 추가.
8. 테스트를 작성하고 `./gradlew build` 실행. 결과를 그대로 보고한다.

계층·네이밍 규칙은 `CLAUDE.md`, 응답·예외 규격은 `.claude/rules/common-response.md`를 따른다.
