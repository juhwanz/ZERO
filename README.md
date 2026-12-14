# ZERO

결제할 때 같은 은행의 개인계좌 두 개에서 정해진 비율만큼 출금하는 체크카드 모의 프로젝트.

## 실행

Java 21과 Docker가 필요하다. Desktop의 `ZERO` 폴더에서 실행한다.

```shell
docker compose up -d --wait
./gradlew bootRun
```

서버는 기본 포트 `18080`, 로컬 PostgreSQL은 `127.0.0.1:15432`를 사용한다. 앱 시작 시 Flyway가 [V1__init.sql](src/main/resources/db/migration/V1__init.sql)을 적용한다. DB 연결을 바꿀 때는 `ZERO_DB_URL`, `ZERO_DB_USER`, `ZERO_DB_PASSWORD`를 사용한다.

```shell
docker compose exec postgres psql -U zero -d zero -c '\dt'
```

## 개발 환경

처음 클론한 뒤 한 번 실행한다. 커밋 전에 포맷 검사가 돈다.

```shell
git config core.hooksPath .githooks
```

- 전체 검사(CI와 동일): `./gradlew check`
- 포맷 자동 수정: `./gradlew spotlessApply`
- AI 에이전트 작업 규칙: [AGENTS.md](AGENTS.md), 설계 문서: [docs/](docs/README.md)

## 구현 범위

[Notion ERD v1.4](https://app.notion.com/p/05-4326a9dfffa481178473f8687c6c65b9)의 1단계 테이블 9개를 초기 스키마에 반영했다. 현재는 DB 연결과 스키마 초기화까지 갖췄으며, 결제 API와 출금 로직은 구현 전이다.

첫 구현은 동일 은행의 두 계좌에서 6만 원을 3만 원씩 분담하는 흐름이다. 정상 승인, 한쪽 잔액 부족, 첫 번째 출금 직후 예외, 동일 승인 요청 재전송을 PostgreSQL에서 확인한다. 각 실패 뒤에는 두 계좌의 잔액과 해당 원장 내역을 확인한다.
