# 코드 컨벤션

Claude와 Codex가 같은 모양의 코드를 쓰기 위한 규칙이다. **✓ 표시는 테스트가 강제한다**(`ArchitectureRulesTest`, `ModularityTest`, Spotless). 규칙을 바꾸려면 이 문서와 테스트를 같은 PR에서 고친다.

## 1. 계층 책임 (ADR-002)

| 계층 | 하는 일 | 하지 않는 일 |
| --- | --- | --- |
| `api` | 컨트롤러, 요청·응답 DTO, 입력 형식 검증(Bean Validation), DTO ↔ 명령 변환 | 비즈니스 판단, 트랜잭션 |
| `application` | 유스케이스 서비스, **트랜잭션 경계** ✓, 잠금 순서 조율, 다른 모듈 호출 | SQL 작성, 계산 규칙 구현 |
| `domain` | 순수 도메인 객체와 규칙(분담·대납·끝전 계산 등) | 스프링·MyBatis 의존 ✓, DB 접근 |
| `infrastructure` | MyBatis 매퍼, 외부 연동 구현 | 비즈니스 판단 |

- 다른 모듈에 공개할 타입은 모듈 최상위 패키지에 둔다 ✓ (`common`은 전체 공개).
- **다른 모듈에 기능을 공개할 때**: 최상위 패키지에 공개 인터페이스 `<모듈>Api`를 두고, 구현 `<모듈>ApiService`는 `application`에 둔다. 다른 모듈은 인터페이스만 주입받는다. 최상위 패키지에는 공개 인터페이스, DTO, 이벤트만 두고 스프링 빈 구현은 두지 않는다 ✓. (구현을 직접 참조하면 `ModularityTest`가 막는다 ✓)

  ```java
  // com/zero/ledger/LedgerApi.java (공개)
  public interface LedgerApi { Optional<Long> balanceOf(long accountId); }

  // com/zero/ledger/application/LedgerApiService.java (내부)
  @Service
  class LedgerApiService implements LedgerApi {
      @Override
      @Transactional(readOnly = true)
      public Optional<Long> balanceOf(long accountId) { ... }
  }
  ```
- 모듈 사이 이벤트(알림, 아웃박스)의 형태는 `notification`을 만들 때 정한다. 그 전에는 이벤트를 만들지 않는다.
- 의존성은 **생성자 주입**만 쓴다 ✓(필드·setter에 `@Autowired`·`@Inject`·`@Resource`·`@Value` 금지). 필드는 `private final`.

## 2. 이름

| 대상 | 규칙 | 예 |
| --- | --- | --- |
| 컨트롤러 | `<대상>Controller` | `AuthorizationController` |
| 서비스 | 유스케이스마다 `<동사><대상>Service` 하나 (`application`) | `ApprovePaymentService`, `RefundPaymentService` |
| 공개 API | 최상위 `<모듈>Api` 인터페이스 + `application`의 `<모듈>ApiService` 구현 | `LedgerApi`, `LedgerApiService` |
| 설정값 | `<모듈>Properties` record + `@ConfigurationProperties("zero.<모듈>")` | `LedgerProperties` (`zero.ledger.cutoff-time`) |
| 매퍼 | `infrastructure`의 `<테이블>Mapper` 인터페이스에 `@Mapper` ✓ + 같은 이름의 XML. XML `namespace`는 인터페이스 전체 이름 ✓. 다른 용도(변환기 등)에는 `Mapper`라는 이름을 쓰지 않는다 | `AccountMapper`, `mapper/ledger/AccountMapper.xml` |
| 요청·응답 DTO | `<동작>Request`, `<동작>Response` | `ApproveRequest` |
| 상태값 | `<대상>Status` enum, DB에는 이름 그대로 저장 | `AuthorizationStatus.APPROVED` |
| 오류 코드 | 모듈별 `<모듈>ErrorCode` enum, 값은 대문자 스네이크 | `PaymentErrorCode.IDEMPOTENCY_KEY_CONFLICT` |
| 테스트 | 클래스 `<대상>Test`, 메서드는 한국어 문장 | `잔액이_부족하면_대납한다` |

## 3. 타입

- **DTO는 `record`**로 만든다. 요청 DTO의 숫자 필드에 값이 없거나 `null`이면 400이 난다(`fail-on-null-for-primitives`). 선택 입력이면 `Long` 같은 래퍼 타입을 쓴다. 이 설정은 앱 전체 JSON에 적용되므로, 외부 API 응답을 읽는 DTO도 `null`이 올 수 있는 필드는 래퍼 타입으로 만든다. 입력 검증은 `api`의 요청 DTO에 Bean Validation(`@NotNull`, `@Positive` 등) + 컨트롤러 파라미터 `@Valid`.
- **Lombok은 쓰지 않는다** ✓. `record`와 생성자로 충분하다.
- **도메인 객체는 setter를 두지 않는다.** 상태 변경은 의미 있는 이름의 메서드로 한다(예: `approve()`, `decline(reason)`). 매퍼는 XML `<constructor>`로 생성자를 호출해 도메인 객체를 만든다(6장). 도메인 객체에 MyBatis용 기본 생성자나 어노테이션을 두지 않는다.
- **설정값**: `@ConfigurationProperties` record로 묶는다(키는 `zero.<모듈>.*`). `@Value`는 쓰지 않는다 ✓. 예: 일마감 시각(ADR-008), `lock_timeout`.
- **null**: 없을 수 있는 조회 결과는 `Optional`로 반환한다. 컬렉션은 null 대신 빈 컬렉션. 파라미터에 null을 넘기지 않는다.
- **금액**: `long`(원 단위) (ADR-010). 연산은 `Math.addExact`·`subtractExact`·`multiplyExact`. 비율 분담과 끝전은 `payment`의 분담 계산기에서만 계산한다.
- **비율**: `int`(0~100, DB `split_ratio SMALLINT`). 분담 금액은 `Math.multiplyExact(amount, ratio) / 100`처럼 정수로 계산하고, 나머지는 끝전 규칙(POL-01-5)으로 처리한다.
- **실수형 금지**: `double`·`float`(래퍼 포함)를 필드, 파라미터, 반환 타입, 타입 인자에 쓰지 않는다 ✓. `Math.round`·`floor`·`ceil`·`rint` 호출 금지 ✓. 메서드 안의 지역 변수 실수 연산(`amount * 0.3`)은 정적 검사로 잡지 못하므로 리뷰에서 본다.
- **시간**: 현재 시각은 주입받은 `Clock`에서만 가져온다 ✓ (`OffsetDateTime.now(clock)`). `System.currentTimeMillis()`, `new Date()`, `Clock.system*()`도 금지 ✓(시스템 시계는 `ClockConfig` 빈 하나). 시각은 **`OffsetDateTime` 하나만** 쓴다(DB `timestamptz`, PostgreSQL JDBC 기본 지원). `Instant`·`LocalDateTime`·`ZonedDateTime`은 필드, 파라미터, 반환 타입에 쓰지 않는다. `Optional<Instant>`처럼 타입 인자 안에도 쓰지 않는다 ✓. 경과 시간 측정에는 `System.nanoTime()`을 써도 된다.
- **달력 날짜**: `LocalDate`. 시각에서 달력 날짜를 구할 때는 `ServiceTime.calendarDateOf(time)`을 쓴다. `OffsetDateTime.toLocalDate()`·`toLocalDateTime()`·`toLocalTime()` 직접 호출은 금지 ✓(오프셋이 UTC면 서울 0~9시가 전날이 된다). 기준 시간대는 `ServiceTime.ZONE`(Asia/Seoul).
- **영업일은 달력 날짜가 아니다**: 일마감 시각(기본 23:30) 이후 거래는 다음 영업일이다(ADR-008, POL-12). 영업일은 `ledger`의 영업일 계산 한 곳에서만 구한다(아직 구현 전, 23:29·23:31 경계 테스트를 함께 둔다). `calendarDateOf`나 SQL `::date`로 영업일을 대신하지 않는다. 영업일로 조회·집계할 때는 저장된 `business_date` 컬럼을 쓴다.
- **DB와 시간대**: DB 세션 시간대는 `Asia/Seoul`로 고정된다(`connection-init-sql`). SQL의 `::date`, `date_trunc`, `CURRENT_DATE`는 서울 기준 **달력 날짜**다(영업일 아님). MyBatis로 읽은 `OffsetDateTime`은 서울 오프셋(+09:00)으로 바뀌어 온다(`OffsetDateTimeTypeHandler`). `JdbcTemplate`로 직접 읽으면 UTC로 오므로 앱 코드에서는 매퍼만 쓴다 ✓.
- **시각 비교**: 오프셋이 다른 `OffsetDateTime`은 같은 순간이어도 `equals`가 `false`다(예: 요청으로 받은 `+00:00` 값). 그러므로 `isEqual`/`isBefore`/`isAfter`로 비교한다. 테스트는 AssertJ `isAtSameInstantAs`(또는 `isEqualTo`)를 쓰고 JUnit `Assertions`(`assertEquals` 등)는 쓰지 않는다 ✓.
- **ID**: `long`. 다른 모듈의 객체는 ID로만 참조한다(ADR-001).
- **상태값**: enum. 매퍼 XML에서 이름 그대로 매핑된다(MyBatis 기본).

## 4. 예외와 오류 응답

- 처리할 수 없는 요청은 `BusinessException(ErrorCode)`을 던진다. 스프링 `ResponseStatusException`은 쓰지 않는다 ✓. 전역 핸들러(`GlobalExceptionHandler`)가 응답으로 바꾼다.
- 오류 응답 형식은 하나다: `{"code": "...", "message": "...", "requestId": "..."}` (`ApiErrorResponse`).
- 스프링 MVC 표준 오류는 원래 상태 코드로 응답한다: 없는 경로 404 `NOT_FOUND`, 메서드 불일치 405 `METHOD_NOT_ALLOWED`, 헤더 누락·형식 오류·검증 실패 400 `INVALID_REQUEST`. 새 컨트롤러에서 이를 따로 처리하지 않는다.
- 예상하지 못한 예외는 `INTERNAL_ERROR`로 응답하고, 원인은 로그에만 남긴다(응답에 내부 정보를 넣지 않는다).
- **결제 거절은 예외가 아니다.** 잔액 부족, 계좌 정지, 한도 초과, TIMEOUT은 정상 응답(`DECLINED` + 거절 사유)이다. 예외는 요청 자체가 잘못됐거나(같은 멱등성 키·다른 내용 등) 시스템 오류일 때만 쓴다.
- 예외를 잡아서 삼키지 않는다. 잡으면 의미 있는 예외로 바꾸거나 로그를 남기고 다시 던진다.

## 5. 로깅

- SLF4J를 쓴다. `System.out`·`System.err`·`printStackTrace` 금지 ✓.
- 요청 ID는 MDC로 자동 출력된다(`RequestIdFilter`). 직접 넣지 않는다.
- **남기지 않는 것**: 카드번호 원문(NFR-06은 저장 금지이므로 로그도 마스킹), 클라이언트가 보낸 원문 값(로그 위조 방지). 잔액과 회원 이름도 남기지 않는다. 이것은 정책(POL)이 아니라 이 문서의 결정이다. 로그는 ID와 금액, 상태, 오류 코드로 추적한다.
- 수준: 거절·비즈니스 오류는 `INFO`, 재시도로 회복된 문제는 `WARN`, 예상하지 못한 오류는 `ERROR`(스택 포함).

## 6. SQL과 MyBatis (ADR-009)

- `SELECT *`(`a.*` 포함)를 쓰지 않는다. 컬럼을 명시한다 ✓.
- 값은 `#{}`로 바인딩한다. `${}` 문자열 치환 금지 ✓.
- 잠금 쿼리는 `ORDER BY id` + `FOR UPDATE`로 항상 같은 순서로 잠근다(ADR-004).
- 잠금 대기 제한은 트랜잭션 안에서 `SET LOCAL lock_timeout`으로 건다.
- 원장(`ledger_transaction`, `ledger_entry`)에는 INSERT만 쓴다. UPDATE·DELETE 문을 만들지 않는다 ✓(NFR-05). 같은 `ledger` 모듈의 `account`는 잔액 변경을 위해 UPDATE한다.
- 매퍼는 `@Mapper`로 등록한다. `@MapperScan`은 쓰지 않는다 ✓.
- 결과는 `resultMap`의 `<constructor>`로 도메인 객체를 만든다. 인자는 생성자 순서대로 쓰고 `javaType`을 적는다(원시 타입은 `_long`, `_int`). 단건 조회는 `Optional<도메인>`을 반환한다.

  ```xml
  <resultMap id="account" type="com.zero.ledger.domain.Account">
      <constructor>
          <idArg column="id" javaType="_long"/>
          <arg column="balance" javaType="_long"/>
          <arg column="status" javaType="com.zero.ledger.domain.AccountStatus"/>
      </constructor>
  </resultMap>
  ```
- 매퍼마다 통합 테스트를 둔다(7장).

## 7. 테스트

| 종류 | 대상 | 방법 |
| --- | --- | --- |
| 단위 | `domain` 순수 객체 | 스프링 없이 `new`로 생성. 가장 많이 쓴다 |
| 통합 | 매퍼, 서비스, 동시성 | `IntegrationTest`를 상속한다. 테스트마다 시작 전에 모든 테이블을 비우므로 다른 테스트의 데이터에 기대지 않는다 |
| 웹 | 컨트롤러, 오류 응답 | `IntegrationTest` + `@AutoConfigureMockMvc`. `@WebMvcTest`는 쓰지 않는다(실제 필터·핸들러·DB까지 함께 확인) |

- 본문은 given / when / then 순서로 쓰고, 빈 줄로 구분한다.
- 테스트 코드는 필드 주입(`@Autowired`)을 써도 된다. 생성자 주입 규칙은 `src/main`에만 적용된다.
- 통합 테스트에 `@Transactional` 롤백을 쓰지 않는다. 동시성 테스트와 동작이 달라진다. 정리는 `IntegrationTest`가 한다.
- 시각은 고정한다. 단위 테스트는 `Clock.fixed(...)`를 직접 넘긴다. 통합 테스트는 `IntegrationTest`가 넣는 `testClock`(`TestClock.DEFAULT`에서 시작)을 `set`·`advance`로 바꾼다. 테스트마다 `DEFAULT`로 되돌아간다.
- 금액 로직은 "부분 합 = 전체", "원장 분개 합 = 0" 같은 불변식을 함께 검증한다(아키텍처 5.2).
- 테스트를 지우거나 기대값을 바꿔서 통과시키지 않는다. 기대값이 틀렸다고 판단하면 근거(POL·ADR)를 적고 사용자에게 확인한다.

## 8. API

API 명세(`docs/api.md`)는 첫 API를 만들 때 작성한다. 그 전까지 기본값:
- 경로는 `/api/v1/<복수형-리소스>`, JSON 필드는 camelCase.
- 성공 응답은 감싸지 않고 응답 DTO를 그대로 보낸다. 오류만 `ApiErrorResponse` 형식이다.
- 금액은 JSON 정수(원), 시각은 오프셋이 있는 ISO-8601 문자열.
- 멱등성 키는 `Idempotency-Key` 헤더(POL-11).

## 9. 리뷰 점검 목록

테스트가 강제하지 못하는 규칙이다(✓ 표시가 없는 것). 리뷰어(Claude·Codex)는 PR마다 이 목록을 확인하고, 어긴 곳은 파일:줄로 지적한다. 같은 지적이 두 번 나오면 테스트로 강제할 방법을 찾는다.

**정확성 (금액·시간)**
- [ ] 금액 연산은 `Math.*Exact`를 쓰고, 메서드 안에 실수 연산(`amount * 0.3`)이 없다
- [ ] 비율 분담과 끝전 계산이 `payment`의 분담 계산기 밖에 없다
- [ ] 영업일을 `calendarDateOf`나 SQL `::date`로 대신하지 않는다 (ADR-008)
- [ ] 시각을 `equals`로 비교하지 않는다 (`isEqual`/`isBefore`/`isAfter`)
- [ ] 잠금 쿼리는 `ORDER BY id` + `FOR UPDATE`, 대기 제한은 `SET LOCAL lock_timeout` (ADR-004)
- [ ] 결제 거절을 예외로 던지지 않는다 (`DECLINED` + 사유)

**계층과 이름**
- [ ] 컨트롤러에 비즈니스 판단이 없고, 서비스에 SQL이 없다
- [ ] 서비스는 유스케이스마다 `<동사><대상>Service` 하나, DTO는 `record`와 `<동작>Request`/`Response`
- [ ] 도메인 객체에 setter가 없고, 상태 변경은 의미 있는 메서드로 한다
- [ ] 없을 수 있는 단건 조회는 `Optional`, 컬렉션은 빈 컬렉션을 반환한다
- [ ] 모듈별 오류는 `<모듈>ErrorCode` enum과 `BusinessException`으로 낸다

**예외와 로깅**
- [ ] 잡은 예외를 삼키지 않는다
- [ ] 로그에 카드번호 원문, 잔액, 회원 이름, 클라이언트가 보낸 원문 값이 없다
- [ ] 로그 수준: 거절·비즈니스 오류 `INFO`, 회복된 문제 `WARN`, 예상 못 한 오류 `ERROR`

**테스트**
- [ ] 매퍼마다 통합 테스트가 있다
- [ ] 금액 로직은 "부분 합 = 전체", "분개 합 = 0" 불변식과 실패 상황(잔액 부족, 중간 예외, 재전송) 테스트가 있다
- [ ] 본문이 given / when / then 순서이고, 통합 테스트에 `@Transactional` 롤백이 없다
- [ ] 테스트를 지우거나 기대값을 근거 없이 바꾸지 않았다
