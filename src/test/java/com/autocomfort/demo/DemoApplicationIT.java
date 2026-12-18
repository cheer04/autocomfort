package com.autocomfort.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Приложение поднимается целиком, миграции проходят. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class DemoApplicationIT {

    @Test
    void contextLoads() {
    }
}
