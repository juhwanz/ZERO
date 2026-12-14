package com.zero.common.time;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * 서비스 기준 시간대와 시각 → 날짜 변환. 스프링에 의존하지 않아 domain에서도 쓴다.
 * DB에서 읽은 OffsetDateTime은 UTC 오프셋으로 돌아오므로, 날짜는 반드시 여기서 기준 시간대로 바꿔 구한다.
 */
public final class BusinessTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    private BusinessTime() {}

    /** 시각이 속한 기준 시간대(Asia/Seoul)의 날짜. 오프셋이 무엇이든 같은 순간이면 같은 날짜다. */
    public static LocalDate dateOf(OffsetDateTime time) {
        return time.atZoneSameInstant(ZONE).toLocalDate();
    }
}
