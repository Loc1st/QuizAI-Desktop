package com.quizai.server.auth;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** V6-only storage, deliberately isolated from the legacy users schema. */
@Repository
@Profile({"v2-dev", "v2-test"})
public class AccountStore {
    public record Row(AccountDtos.User user, String passwordHash, String status) {
        @Override public String toString() { return "AccountRow[REDACTED]"; }
    }
    private final JdbcTemplate jdbc;
    public AccountStore(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private static Row row(ResultSet rs, int index) throws SQLException {
        return new Row(new AccountDtos.User(rs.getObject("id", UUID.class), rs.getString("email_normalized"), rs.getString("role"),
                rs.getString("display_name"), rs.getString("username_normalized"), rs.getString("phone_normalized"),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant()), rs.getString("password_hash"), rs.getString("status"));
    }
    public Optional<Row> find(AccountPolicy.Identifier identifier) {
        String column = switch (identifier.kind()) { case "EMAIL" -> "email_normalized"; case "PHONE" -> "phone_normalized"; case "USERNAME" -> "username_normalized"; default -> throw new IllegalArgumentException(); };
        return jdbc.query("SELECT * FROM users WHERE " + column + "=?", AccountStore::row, identifier.value()).stream().findFirst();
    }
    public Optional<Row> find(UUID id) { return jdbc.query("SELECT * FROM users WHERE id=?", AccountStore::row, id).stream().findFirst(); }
    public void lock() { jdbc.execute("SELECT pg_advisory_xact_lock(81722024001)"); }
    public boolean activeExam(UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM attempts a JOIN assignment_recipients r ON r.id=a.recipient_id WHERE r.student_id=? AND a.status='IN_PROGRESS')", Boolean.class, id));
    }
    public void insert(AccountDtos.User user, String hash) {
        jdbc.update("INSERT INTO users(id,email_normalized,password_hash,display_name,username_normalized,phone_normalized,role,status,created_at,updated_at) VALUES(?,?,?,?,?,?,?,'ACTIVE',?,?)",
                user.id(), user.email(), hash, user.displayName(), user.username(), user.phone(), user.role(), Timestamp.from(user.createdAt()), Timestamp.from(user.updatedAt()));
    }
    public boolean update(AccountDtos.User user, Instant expected) {
        return jdbc.update("UPDATE users SET display_name=?,username_normalized=?,email_normalized=?,phone_normalized=?,updated_at=? WHERE id=? AND updated_at=?",
                user.displayName(), user.username(), user.email(), user.phone(), Timestamp.from(user.updatedAt()), user.id(), Timestamp.from(expected)) == 1;
    }
    public void password(UUID id, String hash, Instant now) {
        jdbc.update("UPDATE users SET password_hash=?,updated_at=? WHERE id=?", hash, Timestamp.from(now), id);
        jdbc.update("UPDATE auth_sessions SET revoked_at=? WHERE user_id=? AND revoked_at IS NULL", Timestamp.from(now), id);
    }
}
