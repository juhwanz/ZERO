package com.zero.common.persistence;

import com.zero.common.time.BusinessTime;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

/**
 * MyBatis의 기본 OffsetDateTime 처리를 대신한다.
 * PostgreSQL JDBC는 timestamptz를 항상 UTC 오프셋으로 돌려주므로, 읽을 때 기준 시간대(Asia/Seoul) 오프셋으로 바꾼다.
 * 그래야 getDayOfMonth(), getHour(), toLocalDate() 같은 값이 서울 기준이 된다. 순간(instant)은 바뀌지 않는다.
 * application.yml의 mybatis.type-handlers-package로 등록한다.
 */
@MappedTypes(OffsetDateTime.class)
public class OffsetDateTimeTypeHandler extends BaseTypeHandler<OffsetDateTime> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, OffsetDateTime parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setObject(i, parameter);
    }

    @Override
    public OffsetDateTime getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toBusinessOffset(rs.getObject(columnName, OffsetDateTime.class));
    }

    @Override
    public OffsetDateTime getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toBusinessOffset(rs.getObject(columnIndex, OffsetDateTime.class));
    }

    @Override
    public OffsetDateTime getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toBusinessOffset(cs.getObject(columnIndex, OffsetDateTime.class));
    }

    private static OffsetDateTime toBusinessOffset(OffsetDateTime value) {
        return value == null ? null : value.atZoneSameInstant(BusinessTime.ZONE).toOffsetDateTime();
    }
}
