/**
 * 승인 게이트웨이: 요청 수신, 멱등성, 승인 상태, 망취소 수신. 의존: payment, common.
 */
@ApplicationModule(allowedDependencies = {"payment", "common"})
package com.zero.authorization;

import org.springframework.modulith.ApplicationModule;
