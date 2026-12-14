package com.zero.support;

import com.zero.common.time.BusinessTime;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 통합 테스트에서 현재 시각을 고정한다. 테스트 클래스에 @Import(FixedClockConfiguration.class)를 붙인다.
 * 기존 clock 빈을 덮어쓰지 않고 @Primary 빈을 하나 더 둔다(스프링은 빈 덮어쓰기를 막는다).
 */
@TestConfiguration(proxyBeanMethods = false)
public class FixedClockConfiguration {

    public static final OffsetDateTime NOW = OffsetDateTime.parse("2026-01-02T10:00:00+09:00");

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(NOW.toInstant(), BusinessTime.ZONE);
    }
}
