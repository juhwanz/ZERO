package com.zero;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** ADR-001 모듈 경계 규칙을 강제한다. 허용된 의존 방향은 각 모듈의 package-info.java에 있다. */
class ModularityTest {

    @Test
    void 모듈_의존_규칙을_지킨다() {
        ApplicationModules.of(ZeroApplication.class).verify();
    }
}
