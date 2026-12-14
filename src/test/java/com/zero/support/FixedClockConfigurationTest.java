package com.zero.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import(FixedClockConfiguration.class)
class FixedClockConfigurationTest extends IntegrationTest {

    @Autowired
    Clock clock;

    @Test
    void 주입받은_Clock은_고정된_시각을_돌려준다() {
        assertThat(OffsetDateTime.now(clock)).isAtSameInstantAs(FixedClockConfiguration.NOW);
    }

    @Test
    void DB에서_읽은_시각은_오프셋이_달라도_같은_순간이다() {
        OffsetDateTime read =
                jdbc.queryForObject("SELECT ?::timestamptz", OffsetDateTime.class, FixedClockConfiguration.NOW);

        assertThat(read.equals(FixedClockConfiguration.NOW)).isFalse(); // equals는 오프셋까지 비교한다
        assertThat(read.isEqual(FixedClockConfiguration.NOW)).isTrue();
        assertThat(read).isAtSameInstantAs(FixedClockConfiguration.NOW);
    }
}
