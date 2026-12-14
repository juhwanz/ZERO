# 데이터 모델

> 출발점: Notion "05 ERD" v1.4 (2026-12-10). 이후 변경은 여기에 먼저 반영하며, Notion과 다르면 이 파일이 맞다.
> **이미 만든 테이블은 마이그레이션(`src/main/resources/db/migration/`)이 기준이다.** 이 문서는 설계 의도, 앞으로 만들 테이블, 그리고 현재 스키마와 설계의 차이를 기록한다.
> 스키마 변경 절차는 `add-migration` 스킬을 따른다.

## 1. 현재 스키마 (V1, MVP 1단계)

| 테이블 | 소유 모듈 | 주요 컬럼 | 비고 |
| --- | --- | --- | --- |
| member | couple | id, name, created_at | |
| account | ledger | id, owner_member_id, type(PERSONAL·PASS_THROUGH·MERCHANT_PAYABLE), status(ACTIVE·SUSPENDED·CLOSED), balance | 개인계좌만 주인 있음 |
| couple | couple | id, pass_through_account_id, created_at | 공동 결제 계좌 1:1 |
| couple_member | couple | PK(couple_id, member_id), linked_account_id, split_ratio, consented_at, left_at | 활성 커플은 1인당 1개 |
| card | authorization | id, couple_id, holder_member_id, last_four, status | 카드번호 원문 미저장(NFR-06) |
| payment_authorization | authorization | id, card_id, idempotency_key, request_hash, amount, refunded_amount, status, decline_reason, requested_at, deadline_at | status: PENDING·APPROVED·DECLINED·CANCELED·REVERSED |
| payment_split | payment | PK(authorization_id, member_id), account_id, split_ratio, planned_amount(원래 몫), actual_debit_amount(실제 출금액) | 거래별 스냅샷(POL-01-3) |
| ledger_transaction | ledger | id, transaction_no, type, reference_type, reference_id, business_date, created_at | |
| ledger_entry | ledger | id, transaction_id, account_id, amount(입금 +, 출금 −) | |

## 2. 앞으로 만들 테이블 (ERD v1.4 설계)

| 단계 | 테이블 | 소유 모듈 | 설계 컬럼 |
| --- | --- | --- | --- |
| 대납 | iou | settlement | couple_id, source_authorization_id, debtor_member_id, creditor_member_id, amount, remaining_amount, status(OPEN·SETTLED·CANCELED) |
| 대납 | iou_settlement | settlement | iou_id, ledger_transaction_id(항상 필수), settled_by_authorization_id(상계일 때만), method(OFFSET·TRANSFER), amount, created_at |
| 취소·환불 | refund | payment | idempotency_key UK, authorization_id, amount, type(FULL·PARTIAL), status, created_at |
| 취소·환불 | refund_allocation | payment | refund_id, member_id, account_id, amount |
| 망취소 | payment_reversal | authorization | idempotency_key UK, original_idempotency_key UK, authorization_id(원거래 없으면 NULL), status(APPLIED·PRE_REGISTERED), received_at |
| 나중에 | consent_history | couple | couple_member 참조, action, changed_at |
| 나중에 | outbox_event | notification | aggregate_type, aggregate_id, event_type, payload(jsonb), retry_count, created_at, published_at(NULL이면 미발송) |

새 테이블의 컬럼 이름은 V1의 명명 규칙을 따른다(예: 금액은 `*_amount`, 비율은 `split_ratio`).

## 3. 현재 스키마와 설계의 차이 (결정 필요)

V1을 만들 때 ERD v1.4와 달라진 부분이다. 각 항목은 **필요해지는 기능을 구현할 때** 결정하고, 반영하면 이 표에서 지운다.

| 테이블 | 차이 | 필요해지는 시점 |
| --- | --- | --- |
| account | `version` 컬럼 없음 | ADR-004 낙관적 잠금 측정 |
| couple | `monthly_limit`, `per_tx_limit` 없음 | 한도(POL-06) |
| couple | `status`(PENDING·ACTIVE·DISSOLVED) 없음 | 커플 생성·해체(POL-07) |
| couple | 끝전 부담자 컬럼 없음 (ERD에도 없음) | 승인 분담 계산(POL-01-5) |
| couple_member | 대납 설정(`advance_enabled`, 건당·월간 한도) 없음 | 대납(POL-03) |
| couple_member | ERD는 `withdrawal_agreed`(boolean), V1은 `consented_at`(시각) | 동의 철회(POL-07-1) 구현 시 방식 확정 |
| couple_member | ERD는 별도 `id` PK, V1은 `(couple_id, member_id)` 복합 PK | consent_history 추가 시 참조 키 확정 |
| member | `email` 없음 | 회원 식별 방식 결정 시 |
| card | `issued_at` 없음, V1에는 `last_four` 추가 | 필요 시 |
| payment_authorization | `decided_at` 없음 | 승인·거절 시각 기록이 필요할 때 |
| ledger_entry | `created_at` 없음 | 필요 시 (거래 시각은 ledger_transaction에 있음) |
| ledger_transaction | `type`에 CHECK 없음 (설계: PAYMENT·REFUND·REVERSAL·IOU) | 원장 기록 구현 시 |

컬럼 이름은 V1이 기준이다. ERD의 `ratio`·`ratio_applied`는 `split_ratio`, `share_amount`는 `planned_amount`, `withdrawn_amount`는 `actual_debit_amount`에 해당한다.

## 4. 제약 조건

### 4.1 단일 테이블 (V1에 있는 것 ✓)
| 테이블 | 제약 | 막는 문제 |
| --- | --- | --- |
| account ✓ | `CHECK (balance >= 0)` | 잔액 마이너스 |
| account ✓ | `CHECK ((type = 'PERSONAL') = (owner_member_id IS NOT NULL))` | 개인계좌만 주인 있음 |
| couple ✓ | `UNIQUE (pass_through_account_id)` | 두 커플이 공동 결제 계좌 공유 |
| couple_member ✓ | 부분 유니크 `(member_id) WHERE left_at IS NULL` | 한 사람이 여러 커플에 동시 소속 |
| payment_authorization ✓ | `UNIQUE (idempotency_key)`, `CHECK (amount > 0)`, `refunded_amount BETWEEN 0 AND amount`, `CHECK ((status = 'CANCELED') = (refunded_amount = amount))` | 중복 승인, 초과 환불, 상태 불일치 |
| ledger_transaction ✓ | `UNIQUE (type, reference_type, reference_id)`, `UNIQUE (transaction_no)` | 원장 이중 기록 |
| ledger_entry ✓ | `CHECK (amount <> 0)` | 0원 분개 |
| refund | `UNIQUE (idempotency_key)` | 중복 환불 |
| iou | `CHECK (0 <= remaining_amount AND remaining_amount <= amount)` | 미정산 잔액 오류 |
| payment_reversal | `UNIQUE (original_idempotency_key)` | 원거래 하나에 망취소 여러 번 |
| 모든 status | `CHECK (status IN (...))` | 정의되지 않은 상태 |

### 4.2 복합 외래 키 ("그 커플의 사람, 그 사람의 계좌"를 DB로 보장)
| 참조하는 쪽 | 대상 | 보장 |
| --- | --- | --- |
| couple_member (linked_account_id, member_id) ✓ | account (id, owner_member_id) | 출금 계좌는 본인 계좌 |
| card (couple_id, holder_member_id) ✓ | couple_member (couple_id, member_id) | 카드 소지자는 그 커플 구성원 |
| payment_split (account_id, member_id) ✓ | account (id, owner_member_id) | 출금 계좌는 그 회원 계좌 |
| iou (couple_id, debtor/creditor_member_id) | couple_member (couple_id, member_id) | 채무자·채권자는 그 커플 구성원 |
| refund_allocation (account_id, member_id) | account (id, owner_member_id) | 환불 계좌는 그 회원 계좌 |

### 4.3 코드와 대사로 검증 (DB로 못 막는 규칙)
- 커플 구성원 비율 합계는 100 (두 행을 한 트랜잭션에서 함께 바꾼다)
- 원장 거래 하나의 금액 합계는 0
- 분담의 실제 출금액 합계 = 결제 금액
- 공동 결제 계좌 잔액은 거래가 끝나면 0
- 계좌 잔액 = 해당 계좌 원장 합계 (가맹점 지급 예정 계좌는 승인 때 잔액을 갱신하지 않으므로 제외, 배치로 집계)
- 커플 해체 시 두 구성원의 `left_at`을 채운다
- 출금 전 두 계좌가 ACTIVE인지 확인 (POL-10)
- 망취소가 먼저 오면 PRE_REGISTERED, 뒤늦은 원거래는 승인하지 않음 (POL-09-3)
- 영업일은 일마감(기본 23:30) 기준 (ADR-008)

## 5. 예시: 6만 원 결제 한 건이 남기는 기록

A 잔액 1만, B 잔액 10만, 50:50, B 대납 허용.

| 테이블 | 생기는 행 |
| --- | --- |
| payment_authorization | 6만 원, APPROVED |
| payment_split | A: planned 3만 / actual 1만, B: planned 3만 / actual 5만 |
| iou | A→B 2만 (OPEN) |
| ledger_transaction | PAYMENT 1건 (reference: payment_authorization) |
| ledger_entry | A −1만, 공동 +1만, B −5만, 공동 +5만, 공동 −6만, 가맹점 지급 예정 +6만 (합계 0) |
| account | A 0원, B 5만, 공동 0원 (가맹점 지급 예정은 원장만) |
| outbox_event | 알림 1건 |

## 6. 설계 원칙

- **돈은 정수로만**: 금액은 원 단위 BIGINT, 비율도 정수.
- **원장이 진실**: `account.balance`는 조회용 값이고 근거는 `ledger_entry`다. 대사 배치로 검증한다.
- **부호 있는 금액**: 들어오면 양수, 나가면 음수, 거래 합계는 0.
- **원장은 추가만**: 고치거나 지우지 않고, 취소는 반대 부호 기록을 새로 추가한다.
- **원장 이중 기록 방지**: 결제·환불·상환 하나당 원장 거래 하나.
- **당시 값은 스냅샷**: 결제 당시 비율과 실제 출금액을 `payment_split`에 복사하고, 환불은 이 값을 기준으로 한다.
- **규칙은 DB로도 막는다**: 코드에 버그가 있어도 제약 조건과 복합 외래 키가 마지막으로 막는다.
- **예약어 피하기**: `authorization`은 예약어라 `payment_authorization`, 회원은 `member`.
- **상태는 문자열 + CHECK**.
- **인덱스는 조회 방식에서**: 거래 내역 `(card_id, requested_at)` ✓, PENDING 정리 `deadline_at WHERE status = 'PENDING'` ✓, 아웃박스 `published_at IS NULL` 부분 인덱스.
- **모듈 경계와 외래 키**: 코드에서는 모듈 간 ID로만 참조하되(ADR-001, ADR-009), DB 외래 키는 유지한다. 서비스를 분리할 때 그 경계의 외래 키만 끊는다.

## 7. 남은 과제
- [ ] 비율 단위: 퍼센트 정수 유지 vs 만분율(33.3:66.7 등)
- [ ] 월 한도 검사 방식: 매번 합계 vs 월 사용액 집계 테이블
- [ ] 가맹점별 지급 예정 계좌 분리 여부 (MVP는 하나)
- [ ] 승인·매입·정산 단계 분리 (향후 확장)
