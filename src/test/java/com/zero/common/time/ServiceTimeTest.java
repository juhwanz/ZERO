package com.zero.common.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

/** 달력 날짜 변환만 검증한다. 영업일(23:30 마감, ADR-008) 경계는 ledger의 영업일 계산 테스트가 맡는다. */
class ServiceTimeTest {

    @Test
    void UTC로_읽은_시각도_서울_기준_달력_날짜로_바꾼다() {
        OffsetDateTime utc = OffsetDateTime.parse("2026-01-01T23:00:00Z"); // 서울 2026-01-02 08:00

        assertThat(utc.toLocalDate()).isEqualTo(LocalDate.parse("2026-01-01")); // 직접 바꾸면 하루 어긋난다
        assertThat(ServiceTime.calendarDateOf(utc)).isEqualTo(LocalDate.parse("2026-01-02"));
    }

    @Test
    void 서울_자정_직전과_직후는_다른_달력_날짜다() {
        assertThat(ServiceTime.calendarDateOf(OffsetDateTime.parse("2026-01-01T14:59:59Z")))
                .isEqualTo(LocalDate.parse("2026-01-01"));
        assertThat(ServiceTime.calendarDateOf(OffsetDateTime.parse("2026-01-01T15:00:00Z")))
                .isEqualTo(LocalDate.parse("2026-01-02"));
    }

    @Test
    void 일마감_이후라도_달력_날짜는_당일이다_영업일과_다르다() {
        // 서울 23:45. ADR-008의 영업일로는 다음 날이지만, 달력 날짜는 당일이다.
        assertThat(ServiceTime.calendarDateOf(OffsetDateTime.parse("2026-01-01T23:45:00+09:00")))
                .isEqualTo(LocalDate.parse("2026-01-01"));
    }
}
