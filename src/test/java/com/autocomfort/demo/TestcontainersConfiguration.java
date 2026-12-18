package com.autocomfort.demo;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Настоящий PostgreSQL 17 в Docker для интеграционных тестов (*IT).
 * {@code @ServiceConnection}: Spring сам возьмёт адрес, логин и пароль контейнера
 * вместо значений из application.yaml. Flyway накатит V1…V5 на чистую базу.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:17"));
    }
}
