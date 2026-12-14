package com.zero.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * 통합 테스트에서 시스템 시계 대신 TestClock을 쓴다. IntegrationTest가 자동으로 가져온다.
 * 기존 clock 빈을 덮어쓰지 않고 @Primary 빈을 하나 더 둔다(스프링은 빈 덮어쓰기를 막는다).
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestClockConfiguration {

    @Bean
    @Primary
    TestClock testClock() {
        return new TestClock();
    }
}
