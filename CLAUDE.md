# Cookii-BE

Java 21, Spring Boot 4.2, Gradle, JPA. 로컬(`local` 프로필)과 운영(`prod` 프로필) 모두 MySQL, Redis를 쓴다. 로컬은 Docker로 띄우고 테스트는 H2를 쓴다.

```bash
docker compose up -d  # 로컬 MySQL, Redis
./gradlew build     # 빌드 + 테스트
./gradlew test
./gradlew bootRun
```

## 패키지 구조 (`com.cookii`)

```
common/   base, config, exception, jwt, properties, response, status/{error,success}
domain/<도메인>/   controller, service, repository, converter, entity, enums, dto/{request,response}
```

## 계층 규칙

- Controller는 Service **하나만** 참조한다.
- Service는 Repository **하나** + Converter **하나**만 참조한다.
- Service는 조회/변경을 나눈다: `UserQueryService`, `UserCommandService`.
- Service의 private 메서드는 그 서비스 안에서 공통으로 쓰는 로직일 때만 만든다.
- Repository는 Spring Data JPA, 복잡한 쿼리는 QueryDSL.
- 조회 결과는 `Optional<T>`로 받고, 없으면 `GeneralException`을 던진다.
- `@Transactional`은 Service 클래스에 선언하고 메서드에서 필요할 때 재정의한다(QueryService는 `readOnly = true`).

## 네이밍

- 클래스 `PascalCase`, 메서드·변수 `camelCase`, 상수 `UPPER_SNAKE_CASE`, 패키지 소문자.
- 메서드
  - Controller: 동사(HTTP Method) + 명사(주체)
  - Service: 동사(HTTP Method) + 명사(목적 대상)
  - 생성 `create`(회원가입은 `register`), 조회 `get[도메인][세부정보]`, 수정 `update`, 삭제 `delete`
- 변수: `orderId`, `userId`처럼 명확하게. `is~` 대신 `~Status`. 복수형은 `~s`.
- 엔티티는 단수형(`User`), 테이블은 복수형(`users`).
- 엔드포인트는 kebab-case 복수형(`/api/users/profile`). 예외: `/auth`.

## 코드 스타일

- 중괄호 `{}`는 항상 쓴다.
- `@Setter` 금지. 객체 생성·변경은 Builder나 의미 있는 메서드로 한다.
- Lombok은 DTO와 단순 모델 클래스에만 제한적으로 쓴다.
- DTO는 `record`, 한 파일에 하나. 변환 팩토리는 `from(...)`.
- 엔티티: `@Entity` `@Table` `@Getter` `@NoArgsConstructor(access = AccessLevel.PROTECTED)` `@AllArgsConstructor` `@Builder`
- 연관관계는 명시하고 기본은 `FetchType.LAZY`(필요하면 batch fetching).
- 인덱스는 개발 완료 후 일괄 적용한다. 지금은 추가하지 않는다.
- 메서드 위에 무슨 함수인지 한 줄 주석. Service는 `/** */` 필수. 긴 함수는 내부 로직도 간단히 설명한다.

## API

- HTTP 메서드는 `GET` `POST` `PATCH` `DELETE`. `PUT`은 쓰지 않는다.
- 모든 응답은 `ApiResponse<T>`(`isSuccess`, `code`, `message`, `data`).
- 생성·수정·삭제(CUD)는 `data`에 대상 `~Id` 하나만 담는다.
- 요청 DTO는 `@Valid`로 검증한다.
- 예외는 `GeneralException(ErrorStatus.X)`로 던지고 `GeneralExceptionAdvice`에서 처리한다.
- 문서화와 API 확인은 Swagger.

## 로깅

SLF4J + Logback, `@Slf4j`. 모니터링은 Actuator. 에러 알림은 Discord Webhook AOP(예정).

## Git

- git flow: `main`(배포), `develop`(개발, 기본). 작업 브랜치는 `develop`에서 `{type}/#이슈번호`.
- 커밋: `[Type] #이슈번호 작업내용`
- `main`·`develop` 직접 push와 force push 금지. push 전에 빌드가 통과해야 한다.
- 설정 파일에 비밀값을 직접 쓰지 않는다. `${ENV_VAR}`를 쓴다.
- 이슈·브랜치·커밋·PR 작업은 `git-flow` 스킬을 따른다.
