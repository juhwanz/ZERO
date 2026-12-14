package com.zero.common.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class BusinessTimeTest {

    @Test
    void UTC로_읽은_시각도_서울_기준_날짜로_바꾼다() {
        OffsetDateTime fromDb = OffsetDateTime.parse("2026-01-01T23:00:00Z"); // 서울 2026-01-02 08:00

        assertThat(fromDb.toLocalDate()).isEqualTo(LocalDate.parse("2026-01-01")); // 직접 바꾸면 하루 어긋난다
        assertThat(BusinessTime.dateOf(fromDb)).isEqualTo(LocalDate.parse("2026-01-02"));
    }

    @Test
    void 서울_자정_직전과_직후는_다른_날짜다() {
        assertThat(BusinessTime.dateOf(OffsetDateTime.parse("2026-01-01T14:59:59Z")))
                .isEqualTo(LocalDate.parse("2026-01-01"));
        assertThat(BusinessTime.dateOf(OffsetDateTime.parse("2026-01-01T15:00:00Z")))
                .isEqualTo(LocalDate.parse("2026-01-02"));
    }
}
