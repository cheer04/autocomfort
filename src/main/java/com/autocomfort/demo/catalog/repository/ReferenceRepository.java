package com.autocomfort.demo.catalog.repository;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.catalog.domain.Brand;
import com.autocomfort.demo.catalog.domain.Category;
import com.autocomfort.demo.catalog.domain.Unit;

/**
 * Справочники для выпадающих списков карточки товара. В v1 они только читаются
 * (заполнены миграцией V2), поэтому интерфейс не выделен: подменять в тестах нечего.
 */
@Repository
public class ReferenceRepository {

    private final JdbcClient jdbc;

    public ReferenceRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Category> categories() {
        return jdbc.sql("SELECT id, name FROM category ORDER BY name").query(Category.class).list();
    }

    public List<Brand> brands() {
        return jdbc.sql("SELECT id, name FROM brand ORDER BY name").query(Brand.class).list();
    }

    public List<Unit> units() {
        return jdbc.sql("SELECT id, code, name FROM unit ORDER BY id").query(Unit.class).list();
    }
}
