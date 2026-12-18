package com.autocomfort.demo.stock.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.stock.domain.Supplier;

@Repository
public class SupplierRepository {

    private final JdbcClient jdbc;

    public SupplierRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Supplier> findAll() {
        return jdbc.sql("SELECT id, name, requisites FROM supplier ORDER BY name").query(Supplier.class).list();
    }

    public Optional<Supplier> findById(Long id) {
        return jdbc.sql("SELECT id, name, requisites FROM supplier WHERE id = :id")
                .param("id", id)
                .query(Supplier.class)
                .optional();
    }
}
