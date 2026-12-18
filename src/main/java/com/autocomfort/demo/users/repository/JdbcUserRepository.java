package com.autocomfort.demo.users.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.users.domain.Role;
import com.autocomfort.demo.users.domain.User;

@Repository
public class JdbcUserRepository implements UserRepository {

    private final JdbcClient jdbc;

    public JdbcUserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<User> findByLogin(String login) {
        return jdbc.sql("""
                SELECT id, login, password_hash, full_name, role
                FROM app_user
                WHERE login = :login
                """)
                .param("login", login)
                .query(this::mapRow)
                .optional();
    }

    @Override
    public Map<Long, String> fullNames(Collection<Long> ids) {
        Map<Long, String> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        jdbc.sql("SELECT id, full_name FROM app_user WHERE id IN (:ids)")
                .param("ids", ids)
                .query((rs, rowNum) -> result.put(rs.getLong("id"), rs.getString("full_name")))
                .list();
        return result;
    }

    private User mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("login"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                Role.valueOf(rs.getString("role")));
    }
}
