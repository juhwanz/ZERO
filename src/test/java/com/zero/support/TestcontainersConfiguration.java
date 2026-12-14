package com.zero.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * 통합 테스트용 PostgreSQL 컨테이너. compose.yaml과 같은 버전(17)을 쓴다.
 * 컨테이너는 JVM에 하나만 띄워 모든 스프링 컨텍스트가 공유한다. @Import 조합이 달라 컨텍스트가 여러 개여도
 * 컨테이너는 늘지 않는다. 테스트 사이 격리는 IntegrationTest의 테이블 비우기가 맡는다.
 * 컨텍스트가 닫혀도 다른 컨텍스트가 쓰고 있으므로 멈추지 않고(destroyMethod = ""), JVM이 끝나면 Testcontainers가 정리한다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    static {
        POSTGRES.start();
    }

    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
        return POSTGRES;
    }
}
