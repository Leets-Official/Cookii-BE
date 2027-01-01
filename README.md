# Cookii-BE

Java 21, Spring Boot 4.2, Gradle, JPA

## 준비물

- JDK 21
- Git
- Docker (선택): MySQL 매핑 테스트에 사용합니다. 없으면 해당 테스트는 건너뜁니다.

## 로컬 실행

별도 DB 설치 없이 H2 메모리 DB(`local` 프로필)로 실행됩니다.

```bash
git clone https://github.com/Leets-Official/Cookii-BE.git
cd Cookii-BE
./gradlew bootRun
```

- Windows PowerShell에서는 `.\gradlew bootRun`을 사용합니다.
- IntelliJ에서는 실행 구성 `Cookii-BE`를 선택해 실행합니다.
- H2는 메모리 DB라 서버를 끄면 데이터가 사라집니다.

| 용도 | 주소 |
|---|---|
| Swagger | http://localhost:8080/swagger-ui/index.html |
| 헬스 체크 | http://localhost:8080/api/health |
| H2 콘솔 | http://localhost:8080/h2-console |

H2 콘솔 접속 정보: JDBC URL `jdbc:h2:mem:cookii`, User Name `sa`, Password 없음

## 빌드와 테스트

```bash
./gradlew build     # 빌드 + 테스트
./gradlew test      # 테스트만
```

## 운영 실행 (`prod` 프로필)

MySQL 8.0을 사용합니다. 빈 데이터베이스를 만들어 두면 실행할 때 Flyway가 테이블을 생성합니다.

| 환경변수 | 설명 |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | 예: `jdbc:mysql://localhost:3306/cookii` |
| `DB_USERNAME` | DB 계정 |
| `DB_PASSWORD` | DB 비밀번호 |
| `SWAGGER_ENABLED` | Swagger 노출 여부. 기본값 `false` |

```bash
./gradlew bootJar
java -jar build/libs/Cookii-BE-0.0.1-SNAPSHOT.jar
```

## DB 스키마 변경

- 마이그레이션 파일 위치: `src/main/resources/db/migration`
- 적용된 파일은 수정하지 않고 `V2__설명.sql`처럼 새 파일을 추가합니다.
- 로컬 H2는 Flyway를 쓰지 않고 Hibernate가 엔티티 기준으로 테이블을 만듭니다.

## 협업 규칙

코드, API, Git 컨벤션은 [CLAUDE.md](CLAUDE.md)를 따릅니다.
