# ADR-003. 데이터베이스

**상태:** 결정됨 (2026-12-10)

## 배경
행 잠금, 격리 수준, 제약 조건이 정합성 설계의 중심이다. 개발자는 PostgreSQL을 처음 쓴다.

## 평가 기준
잠금·격리 예측 가능성(높음), 제약 조건 표현력(중간), 채용 시장 친숙도(중간), 학습 가치(중간), 테스트 환경 지원(낮음, 후보 모두 Testcontainers 지원).

## 대안 비교
| 기준 | PostgreSQL | MySQL 8 | MariaDB |
| --- | --- | --- | --- |
| 잠금·격리 (높음) | ○ 기본 Read Committed, `lock_timeout` | △ Repeatable Read와 갭 락 | △ |
| 제약 조건 (중간) | ○ CHECK, 부분 유니크 인덱스 | △ | △ |
| 채용 친숙도 (중간) | △ | ○ | △ |
| 학습 가치 (중간) | ○ | △ | △ |

## 결정
**PostgreSQL.** 잔액 CHECK 제약, `lock_timeout`, 멱등성 키 유니크 제약을 활용한다. 금액은 BIGINT(원), 시간은 timestamptz, 스키마는 Flyway.

## 포기한 것
MySQL의 Repeatable Read·갭 락 환경 데드락 대응 경험.

## 재검토 조건
커머스 지원 비중이 커지면 같은 동시성 테스트를 MySQL 8에서도 돌려 비교한다. 그래서 DB 고유 기능은 꼭 필요한 곳에만 쓴다.
