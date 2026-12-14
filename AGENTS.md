# ZERO

같은 은행의 개인계좌 두 개에서 정해진 비율로 나눠 출금하는 체크카드 모의 프로젝트.
Claude Code와 Codex가 함께 작업한다. 이 파일이 두 에이전트 공통 규칙의 원본이다.

## Docs

작업 전에 필요한 문서를 읽는다. 목록과 관리 규칙은 `docs/README.md`.

- `docs/conventions.md`: **코드 컨벤션** (계층, 이름, 타입, 예외, 로깅, SQL, 테스트). 코드를 쓰기 전에 읽는다
- `docs/policy.md`: 서비스 정책(POL)
- `docs/architecture.md`: 모듈 구조, 흐름, 불변식, 테스트 전략
- `docs/erd.md`: 데이터 모델, 앞으로 만들 테이블, 현재 스키마와 설계의 차이
- `docs/adr/`: 설계 결정과 이유
- `docs/exec-plans/`: 여러 PR에 걸친 작업의 실행 계획 (`active/`를 먼저 확인)

## Commands

- 로컬 DB: `docker compose up -d --wait` (PostgreSQL `127.0.0.1:15432`)
- 실행: `./gradlew bootRun` (포트 `18080`)
- 전체 검사(포맷 + 테스트, CI와 동일): `./gradlew check`
- 포맷 자동 수정: `./gradlew spotlessApply`
- 앱 기동 확인(smoke, CI와 동일): `./scripts/smoke.sh`
- 테스트 하나: `./gradlew test --tests '<패키지>.<테스트클래스>'`
- DB 확인: `docker compose exec postgres psql -U zero -d zero -c '\dt'`

## Conventions

- Java 21, Spring Boot 3.5, MyBatis(JPA 아님, ADR-009), Flyway, PostgreSQL 17, Spring Modulith.
- 매퍼 인터페이스는 모듈의 `infrastructure`, XML은 `src/main/resources/mapper/<모듈>/`. 매퍼마다 Testcontainers 통합 테스트를 둔다.
- 포맷은 palantir-java-format(Spotless)이 정한다. 손으로 맞추지 말고 `spotlessApply`를 쓴다.
- 모듈: `com.zero.<모듈>`(authorization, payment, couple, ledger, settlement, notification, common). 허용된 의존 방향은 각 모듈의 `package-info.java`에 있고 `ModularityTest`가 강제한다.
- 다른 모듈에 공개할 타입(서비스, DTO, 이벤트)은 **모듈 최상위 패키지**에 둔다. 하위 패키지(`api`, `application`, `domain`, `infrastructure`)는 모듈 내부 전용이다. 예외: `common`은 전체 공개 모듈이라 하위 패키지(예: `common.web`)도 모든 모듈이 쓸 수 있다.
- 세부 코드 규칙은 `docs/conventions.md`. ✓ 표시된 규칙(시간, 주입 방식, 트랜잭션 위치, 실수형, 도메인 의존성, 공개 API 위치, 매퍼, SQL 등)은 `ArchitectureRulesTest`가 강제한다.
- 금액은 원 단위 `long`(ADR-010). 결제 거절은 예외가 아니라 정상 응답(DECLINED + 사유)이다.
- 주석과 문서는 한국어로 쓴다.
- 의존성 추가는 먼저 사용자에게 묻는다.

## Gotchas

- `main`에 머지된 Flyway 마이그레이션은 수정하지 않는다(CI가 막는다). 변경은 새 버전 파일로 추가한다(`add-migration` 스킬).
- 출금·결제 로직을 바꾸면, 실패 상황(잔액 부족, 중간 예외, 같은 요청 재전송) 뒤에 두 계좌 잔액과 원장 내역이 맞는지 확인하는 테스트를 함께 둔다.
- 도메인 규칙은 `docs/policy.md`(POL 번호)를 따른다. Notion 정책서와 다르면 `docs/policy.md`가 맞다. **미결정** 규칙은 임의로 정하지 말고 사용자에게 묻는다.
- 스키마는 마이그레이션이 기준이고, 설계 의도와 앞으로 만들 테이블은 `docs/erd.md`에 있다. `docs/erd.md` 3장의 차이 항목은 임의로 맞추지 말고, 해당 기능을 구현할 때 사용자에게 확인한다.

## Skills

반복 절차는 `.agents/skills/`에 있다(Claude는 `.claude/skills/`로 같은 파일을 읽는다).

- `add-migration`: DB 스키마 변경
- `handoff`: 작업 인계(`HANDOFF.md` 작성)

## Git

- 브랜치: `feat/<이슈번호>-<짧은-설명>` (수정은 `fix/`, 설정·잡일은 `chore/`)
- 커밋 제목: `<type>: 한국어 설명 (#이슈번호)`, 본문은 `-` 목록으로 무엇을 바꿨는지 쓴다.
- 커밋·푸시·PR 생성·머지는 사용자가 요청할 때만 한다.

## Workflow (Claude ↔ Codex)

개인 프로젝트다. 두 에이전트가 구현, 리뷰, 재리뷰를 번갈아 맡는다.

1. **한 번에 한쪽만 코드를 수정한다.** 리뷰는 동시에 해도 된다.
2. **리뷰어는 지적만 하고 코드를 직접 고치지 않는다.** 지적마다 근거(파일:줄, 재현 방법)를 붙인다.
3. **리뷰 의견은 테스트로 확인한 뒤 반영한다.** 반영하지 않는 의견은 이유를 한 줄 남긴다.
4. **작업을 멈추거나 넘길 때 `HANDOFF.md`를 덮어쓴다.** (Git에 올리지 않는 로컬 파일)
   - 작업 중인 브랜치와 목표
   - 한 일 / 남은 일
   - 시도했다가 실패한 것과 그 이유
   작업을 시작할 때 이 파일이 있으면 먼저 읽는다.
5. **완료 기준은 `./gradlew check` 통과다.** API나 설정을 바꿨다면 `./scripts/smoke.sh`도 통과해야 한다. 완료를 보고할 때는 실행한 명령과 결과(통과한 테스트 수, smoke 응답)를 함께 적는다.
6. **여러 PR에 걸친 작업은 `docs/exec-plans/active/`에 실행 계획을 먼저 만든다.** 형식은 `docs/exec-plans/README.md`.

## Code Review Rules

- 우선순위: 정확성(잔액·원장 불일치, 동시성, 멱등성) > 보안(입력 검증, 로그 위조) > 테스트 누락 > 가독성.
- 테스트가 강제하지 못하는 규칙은 `docs/conventions.md` 9장 점검 목록으로 확인한다.
