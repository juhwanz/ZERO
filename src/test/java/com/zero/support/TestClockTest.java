package com.zero.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class TestClockTest extends IntegrationTest {

    @Autowired
    Clock injected;

    @Test
    void 주입받은_Clock은_TestClock이고_기본값에서_시작한다() {
        assertThat(injected).isSameAs(testClock);
        assertThat(OffsetDateTime.now(injected)).isEqualTo(TestClock.DEFAULT);

        testClock.set(OffsetDateTime.parse("2026-01-01T23:29:00+09:00"));
        testClock.advance(Duration.ofMinutes(2));

        assertThat(OffsetDateTime.now(injected)).isEqualTo(OffsetDateTime.parse("2026-01-01T23:31:00+09:00"));
    }

    @Test
    void 다른_테스트에서_바꾼_시각은_남지_않는다() {
        assertThat(OffsetDateTime.now(injected)).isEqualTo(TestClock.DEFAULT);

        testClock.set(OffsetDateTime.parse("2030-01-01T00:00:00+09:00"));
    }

    @Test
    void DB에서_UTC로_읽은_시각은_같은_순간이지만_equals는_다르다() {
        OffsetDateTime read = jdbc.queryForObject("SELECT ?::timestamptz", OffsetDateTime.class, TestClock.DEFAULT);

        assertThat(read.equals(TestClock.DEFAULT)).isFalse(); // JdbcTemplate은 UTC로 읽는다. equals는 오프셋까지 비교한다
        assertThat(read.isEqual(TestClock.DEFAULT)).isTrue();
        assertThat(read).isAtSameInstantAs(TestClock.DEFAULT);
    }
}
