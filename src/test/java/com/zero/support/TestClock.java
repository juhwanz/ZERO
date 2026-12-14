package com.zero.support;

import com.zero.common.time.ServiceTime;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * 통합 테스트용 시계. 기본값은 DEFAULT이고, 테스트 안에서 set·advance로 바꿀 수 있다.
 * IntegrationTest가 테스트마다 시작 전에 DEFAULT로 되돌린다.
 */
public final class TestClock extends Clock {

    public static final OffsetDateTime DEFAULT = OffsetDateTime.parse("2026-01-02T10:00:00+09:00");

    private volatile Instant now = DEFAULT.toInstant();

    public void set(OffsetDateTime time) {
        now = time.toInstant();
    }

    public void advance(Duration duration) {
        now = now.plus(duration);
    }

    void reset() {
        now = DEFAULT.toInstant();
    }

    @Override
    public ZoneId getZone() {
        return ServiceTime.ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(now, zone);
    }

    @Override
    public Instant instant() {
        return now;
    }
}
