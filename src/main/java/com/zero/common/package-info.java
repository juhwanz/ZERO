/**
 * 공통: 예외, 금액 타입, 웹 공통. 다른 모듈에 의존하지 않으며 모든 모듈에 열려 있다.
 */
@ApplicationModule(
        type = ApplicationModule.Type.OPEN,
        allowedDependencies = {})
package com.zero.common;

import org.springframework.modulith.ApplicationModule;
