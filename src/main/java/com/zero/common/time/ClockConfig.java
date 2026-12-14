package com.zero.common.time;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 시스템 시계는 이 빈 하나뿐이다. 현재 시각은 이 Clock을 주입받아 가져온다(ADR-002, ADR-008).
 * 통합 테스트에서는 TestClock(IntegrationTest가 자동으로 넣는다)이 대신한다.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.system(ServiceTime.ZONE);
    }
}
