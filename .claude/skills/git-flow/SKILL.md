---
name: git-flow
description: Cookii-BE의 이슈 생성, 브랜치 생성, 커밋, push, PR 작성 규칙. 깃·GitHub 작업을 할 때 사용한다.
---

# Git 작업 절차

커밋, push, PR 생성은 사용자가 요청했을 때만 한다.

## 1. 이슈
- 기능 단위로 나눈다. 제목 `[Type] 작업내용`.
- 본문은 `.github/ISSUE_TEMPLATE/`의 해당 템플릿을 채운다. 본인 assign, 라벨 설정.

## 2. 브랜치
- `develop`으로 이동해 pull 한 뒤 `{type}/#이슈번호`를 만든다. 예: `feat/#1`, `fix/#2`
- 셸에서는 따옴표로 감싼다: `git switch -c "feat/#1"`

## 3. 커밋
`[Type] #이슈번호 작업내용` (한 줄로 충분하면 본문 생략)

| Type | 용도 |
|---|---|
| Feat | 새 기능 |
| Fix | 버그 수정 |
| Mod | 코드·내부 파일 수정 |
| Add | 부수적인 코드·파일·라이브러리 추가 |
| Delete | 불필요한 코드·파일 삭제 |
| Refactor | 리팩토링 |
| Chore | 버전, 패키지 구조, 이름 변경 등 작은 작업 |
| Rename | 파일·폴더명 수정 |
| Docs | 문서 |
| Comment | 주석 |
| HOTFIX | 배포 버전 긴급 수정 |

- 엔티티 생성, 추가, 수정 등 작업 단위로 쪼갠다.

## 4. Push 전
- `develop`을 pull 받아 충돌을 해결한다.
- `./gradlew build`가 통과해야 한다.
- 비밀값이 담긴 파일이 staged 되지 않았는지 확인한다.

## 5. PR
- base는 `develop`, 제목 `[Type] 이슈 제목`.
- 본문은 `.github/PULL_REQUEST_TEMPLATE.md`를 채운다. `closed #이슈번호`를 넣고, 무엇을 왜 바꿨는지 쓴다.
- 실제로 실행한 테스트만 체크한다. 스크린샷(Swagger, Postman, JUnit)은 사용자에게 첨부를 요청한다.
- 라벨(작업 유형)과 assignee를 지정한다. 리뷰어는 CODEOWNERS가 자동 지정한다.
- 리뷰 2명 후 작성자가 self merge 한다. 머지는 사용자가 한다.
