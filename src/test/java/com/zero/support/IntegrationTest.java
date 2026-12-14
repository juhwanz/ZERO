package com.zero.support;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 실제 PostgreSQL(Testcontainers)에 붙는 통합 테스트의 기반 클래스.
 * 컨테이너와 스프링 컨텍스트는 모든 통합 테스트가 공유하고, 테스트마다 시작 전에 모든 테이블을 비우고 시각을 되돌린다.
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
public abstract class IntegrationTest {

    @Autowired
    protected JdbcTemplate jdbc;

    /** 현재 시각. 테스트마다 TestClock.DEFAULT에서 시작하고, set·advance로 바꾼다. */
    @Autowired
    protected TestClock testClock;

    @BeforeEach
    void 시각을_되돌린다() {
        testClock.reset();
    }

    @BeforeEach
    void 테이블을_비운다() {
        List<String> tables = jdbc.queryForList(
                "SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history'",
                String.class);
        if (!tables.isEmpty()) {
            jdbc.execute("TRUNCATE TABLE " + String.join(", ", tables) + " RESTART IDENTITY CASCADE");
        }
    }
}
