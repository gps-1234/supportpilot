package com.supportpilot.auth;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepository {
    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, UUID tenantId, String email, String passwordHash, String role) {
        jdbc.sql("""
                INSERT INTO users (id, tenant_id, email, password_hash, role)
                VALUES (:id, :tenantId, :email, :passwordHash, :role)""")
            .param("id", id)
            .param("tenantId", tenantId)
            .param("email", email)
            .param("passwordHash", passwordHash)
            .param("role", role)
            .update();
    }

    public Optional<User> findByEmail(String email) {
        return jdbc.sql("SELECT * FROM users WHERE email = :email")
            .param("email", email)
            .query(User.class)
            .optional();
    }
}
