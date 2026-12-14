package com.zero.common.time;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * 서비스 기준 시간대(Asia/Seoul)와 시각 → 달력 날짜 변환. 스프링에 의존하지 않아 domain에서도 쓴다.
 *
 * <p>주의: 달력 날짜는 영업일이 아니다. 영업일은 일마감 시각(기본 23:30) 이후 거래를 다음 날로 넘기므로
 * ledger 모듈의 영업일 계산에서만 구한다(ADR-008, POL-12). 여기서는 시간대 변환만 한다.
 */
public final class ServiceTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    private ServiceTime() {}

    /** 시각이 속한 서울 기준 달력 날짜. 오프셋이 무엇이든 같은 순간이면 같은 날짜다. 영업일이 아니다. */
    public static LocalDate calendarDateOf(OffsetDateTime time) {
        return time.atZoneSameInstant(ZONE).toLocalDate();
    }
}
