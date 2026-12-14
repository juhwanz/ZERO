package com.zero.common.persistence;

import java.time.OffsetDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** OffsetDateTimeTypeHandler 확인용 테스트 매퍼. 값을 DB에 넣었다가 그대로 읽어 온다. */
@Mapper
interface TimeEchoMapper {

    @Select("SELECT CAST(#{time} AS timestamptz)")
    OffsetDateTime echo(@Param("time") OffsetDateTime time);

    @Select("SELECT CAST(#{day} AS date)::text")
    String sqlDateOf(@Param("day") OffsetDateTime time);

    @Select("SELECT current_setting('TimeZone')")
    String sessionTimeZone();
}
