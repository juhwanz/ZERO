package com.zero.common.time;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 현재 시각은 항상 이 Clock에서 가져온다(ADR-002, ADR-008). 테스트에서는 Clock.fixed로 바꿔 끼운다.
 * 영업일 계산 기준 시간대는 Asia/Seoul이다.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    @Bean
    Clock clock() {
        return Clock.system(ZONE);
    }
}
