package com.zero.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** 두 테스트가 각각 한 행을 넣고 한 행만 보이면, 테스트 사이에 테이블이 비워진 것이다. */
class IntegrationTestCleanupTest extends IntegrationTest {

    @Test
    void 첫_번째_테스트는_자기가_넣은_행만_본다() {
        jdbc.update("INSERT INTO member (name) VALUES ('A')");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class))
                .isEqualTo(1);
    }

    @Test
    void 두_번째_테스트도_자기가_넣은_행만_본다() {
        jdbc.update("INSERT INTO member (name) VALUES ('B')");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM member", Long.class))
                .isEqualTo(1);
    }
}
