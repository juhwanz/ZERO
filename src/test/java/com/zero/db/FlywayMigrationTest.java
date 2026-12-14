package com.zero.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.zero.support.TestcontainersConfiguration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlywayMigrationTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void 앱이_뜨면_마이그레이션으로_1단계_테이블이_모두_생긴다() {
        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class);

        assertThat(tables)
                .contains(
                        "member",
                        "account",
                        "couple",
                        "couple_member",
                        "card",
                        "payment_authorization",
                        "payment_split",
                        "ledger_transaction",
                        "ledger_entry");
    }

    @Test
    void 잔액은_음수가_될_수_없다() {
        Long memberId = jdbc.queryForObject("INSERT INTO member (name) VALUES ('A') RETURNING id", Long.class);

        assertThatThrownBy(() -> jdbc.update(
                        "INSERT INTO account (owner_member_id, type, balance) VALUES (?, 'PERSONAL', -1)", memberId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
