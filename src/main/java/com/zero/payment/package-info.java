/**
 * 분담 결제 엔진: 분담·대납 계산, 결제·환불 조율. 의존: couple, ledger, settlement, common. notification은 직접 호출하지 않고 이벤트로만 알린다.
 */
@ApplicationModule(allowedDependencies = {"couple", "ledger", "settlement", "common"})
package com.zero.payment;

import org.springframework.modulith.ApplicationModule;
