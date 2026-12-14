---
name: add-migration
description: ZERO 프로젝트에 DB 스키마 변경(테이블·컬럼·제약·인덱스 추가나 변경)이 필요할 때 쓴다. 새 Flyway 마이그레이션 파일을 만들고, 테스트로 확인하고, 수정 차단 목록을 갱신하는 절차.
---

# Flyway 마이그레이션 추가

이미 커밋된 마이그레이션은 절대 고치지 않는다. 변경은 항상 새 버전 파일로 한다.

## 절차

1. `src/main/resources/db/migration/`에서 가장 큰 버전 번호를 확인하고, 다음 번호로 `V<n>__<영문_스네이크_설명>.sql`을 만든다.
2. 작성 규칙
   - 금액은 `BIGINT`(원 단위), 시각은 `TIMESTAMPTZ`.
   - 상태값은 `VARCHAR` + `CHECK (... IN (...))`.
   - 규칙은 가능하면 DB 제약(CHECK, UNIQUE, FK, 부분 인덱스)으로도 막는다.
   - 기존 행이 있는 테이블에 `NOT NULL` 컬럼을 추가할 때는 기본값이나 백필을 함께 쓴다.
   - 근거가 되는 정책·ADR 번호를 SQL 주석으로 남긴다. 예: `-- POL-01-5`
3. 스키마가 `docs/architecture.md` 3장 표(모듈별 주요 테이블)와 달라지면 문서도 고친다.
4. 제약이 실제로 동작하는지 통합 테스트를 쓴다. `TestcontainersConfiguration`을 `@Import`하는 `@SpringBootTest`로 작성한다(예: `FlywayMigrationTest`).
5. `./gradlew check`가 통과하는지 확인한다.
6. 커밋한 뒤 `.claude/settings.json`의 `permissions.deny`에 새 파일을 추가한다.
   예: `"Edit(/src/main/resources/db/migration/V2__add_remainder_payer.sql)"`
