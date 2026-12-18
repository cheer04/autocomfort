package com.autocomfort.demo.support;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.autocomfort.demo.TestcontainersConfiguration;

/**
 * Одна аннотация вместо двух на каждом интеграционном тесте. Все такие тесты
 * используют одинаковую конфигурацию, поэтому Spring поднимает контекст
 * (и контейнер с базой) один раз на весь прогон.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@Import({TestcontainersConfiguration.class, TestData.class})
public @interface IntegrationTest {
}
