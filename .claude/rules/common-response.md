---
paths:
  - "src/main/java/com/cookii/common/**"
  - "src/main/java/com/cookii/domain/**/controller/**"
  - "src/main/java/com/cookii/domain/**/service/**"
---

# 공통 응답·상태·예외 규격

아래 클래스가 아직 없으면 이 규격대로 만든다. 있으면 실제 코드가 우선이다.

## 상태 코드 (`common/status`)

```java
public interface BaseStatus {
    HttpStatus getHttpStatus();
    String getCode();
    String getMessage();
}
```

- `SuccessStatus`(`status/success`), `ErrorStatus`(`status/error`)는 `BaseStatus`를 구현하는 enum.
- 생성자 순서: `(String code, HttpStatus httpStatus, String message)`
- 코드 형식: `{영역}_{HTTP 상태}` (`COOKII_200`, `AUTH_201`, `COMM_404`)
- 공통 성공: `SUCCESS_200`, `SUCCESS_201`, `SUCCESS_204`
- 공통 에러: `BAD_REQUEST`, `UNAUTHORIZED`, `FORBIDDEN`, `NOT_FOUND`, `METHOD_NOT_ALLOWED`, `INTERNAL_SERVER_ERROR` (`COMM_*`)

## ApiResponse (`common/response`)

- `@Getter @NoArgsConstructor @AllArgsConstructor`, `@JsonPropertyOrder({"isSuccess","code","message","data"})`
- 필드: `@JsonProperty("isSuccess") boolean isSuccess`, `String code`, `String message`, `@JsonInclude(NON_NULL) T data`
- 정적 메서드는 모두 `ResponseEntity`를 반환하고 HTTP 상태는 `BaseStatus`에서 가져온다.
  - `success(status)`, `success(status, data)`, `error(status)`, `error(status, message)`

## 예외 (`common/exception`)

- `GeneralException extends RuntimeException`: `BaseStatus errorStatus` 보유, 메시지는 `errorStatus.getMessage()`.
- `GeneralExceptionAdvice`: `@RestControllerAdvice @Slf4j`, `ResponseEntityExceptionHandler` 상속.

| 대상 | 응답 | 로그 |
|---|---|---|
| `GeneralException` | 해당 `errorStatus` | 5xx는 error, 그 외 warn |
| `IllegalArgumentException` | `BAD_REQUEST` + "잘못된 요청입니다: {message}" | error |
| `NullPointerException` | `INTERNAL_SERVER_ERROR` + Null 참조 안내 메시지 | error |
| `Exception` | `INTERNAL_SERVER_ERROR` | error |
| `handleMethodArgumentNotValid` (override) | `BAD_REQUEST` + 첫 필드 에러 메시지 | - |
| `handleHttpRequestMethodNotSupported` (override) | `METHOD_NOT_ALLOWED` | - |
