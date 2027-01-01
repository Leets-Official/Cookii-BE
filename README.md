# Cookii-BE

Java 21, Spring Boot 4.2, Gradle, JPA

## 준비물

- JDK 21
- Git
- Docker: 로컬 MySQL, Redis와 일부 테스트에 사용합니다.

## 로컬 실행

Docker로 MySQL과 Redis를 띄운 뒤 `local` 프로필로 실행합니다.

```bash
git clone https://github.com/Leets-Official/Cookii-BE.git
cd Cookii-BE
docker compose up -d --wait
./gradlew bootRun
```

- Windows PowerShell에서는 `.\gradlew bootRun`을 사용합니다.
- IntelliJ에서는 실행 구성 `Cookii-BE`를 선택해 실행합니다.
- 테이블은 실행할 때 Flyway가 생성합니다.
- `docker compose down`으로 종료합니다. 데이터는 유지되며, `docker compose down -v`는 데이터까지 삭제합니다.

| 용도 | 주소 |
|---|---|
| Swagger | http://localhost:8080/swagger-ui/index.html |
| 헬스 체크 | http://localhost:8080/api/health |

| 로컬 서비스 | 접속 정보 |
|---|---|
| MySQL | `localhost:3307`, DB `cookii`, 계정 `cookii` / `cookii` |
| Redis | `localhost:6379` |

포트나 계정은 환경변수 `DB_PORT`, `REDIS_PORT`, `DB_USERNAME`, `DB_PASSWORD`로 바꿀 수 있습니다.

## 빌드와 테스트

```bash
./gradlew build     # 빌드 + 테스트
./gradlew test      # 테스트만
```

테스트는 H2를 사용합니다. MySQL, Redis 테스트는 Testcontainers로 실행하며 Docker가 없으면 건너뜁니다.

## 운영 실행 (`prod` 프로필)

MySQL 8.0과 Redis를 사용합니다. 빈 데이터베이스를 만들어 두면 실행할 때 Flyway가 테이블을 생성합니다.

| 환경변수 | 설명 |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | 예: `jdbc:mysql://localhost:3306/cookii` |
| `DB_USERNAME` | DB 계정 |
| `DB_PASSWORD` | DB 비밀번호 |
| `REDIS_HOST` | Redis 주소 |
| `REDIS_PORT` | 기본값 `6379` |
| `REDIS_PASSWORD` | 비밀번호가 없으면 생략 |
| `SWAGGER_ENABLED` | Swagger 노출 여부. 기본값 `false` |

```bash
./gradlew bootJar
java -jar build/libs/Cookii-BE-0.0.1-SNAPSHOT.jar
```

## DB 스키마 변경

- 마이그레이션 파일 위치: `src/main/resources/db/migration`
- 적용된 파일은 수정하지 않고 `V2__설명.sql`처럼 새 파일을 추가합니다.
- 테스트용 H2는 Flyway를 쓰지 않고 Hibernate가 엔티티 기준으로 테이블을 만듭니다.

## 협업 규칙

코드, API, Git 컨벤션은 [CLAUDE.md](CLAUDE.md)를 따릅니다.
