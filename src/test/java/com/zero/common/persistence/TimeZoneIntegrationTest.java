package com.zero.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.zero.support.IntegrationTest;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** JVM 기본 시간대가 무엇이든(로컬은 Asia/Seoul, CI는 UTC일 수 있다) 같은 결과가 나와야 한다. */
class TimeZoneIntegrationTest extends IntegrationTest {

    private static final OffsetDateTime SEOUL_0800 = OffsetDateTime.parse("2026-01-02T08:00:00+09:00");

    @Autowired
    TimeEchoMapper mapper;

    @Test
    void DB_세션_시간대는_JVM과_상관없이_서울이다() {
        assertThat(mapper.sessionTimeZone()).isEqualTo("Asia/Seoul");
    }

    @Test
    void SQL의_날짜_계산은_서울_기준이다() {
        assertThat(mapper.sqlDateOf(SEOUL_0800)).isEqualTo("2026-01-02");
    }

    @Test
    void 매퍼로_읽은_시각은_서울_오프셋이다() {
        OffsetDateTime read = mapper.echo(SEOUL_0800.withOffsetSameInstant(ZoneOffset.UTC));

        assertThat(read.getOffset()).isEqualTo(ZoneOffset.ofHours(9));
        assertThat(read.getDayOfMonth()).isEqualTo(2);
        assertThat(read.getHour()).isEqualTo(8);
        assertThat(read).isEqualTo(SEOUL_0800);
        assertThat(read.equals(SEOUL_0800)).isTrue();
    }

    @Test
    void null은_null로_읽는다() {
        assertThat(mapper.echo(null)).isNull();
    }
}
