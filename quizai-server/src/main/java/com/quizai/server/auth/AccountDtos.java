package com.quizai.server.auth;

import java.time.Instant;
import java.util.UUID;

public final class AccountDtos {
    private AccountDtos() { }
    public record User(UUID id, String email, String role, String displayName, String username,
                       String phone, Instant createdAt, Instant updatedAt) { }
    public record Register(String displayName, String username, String email, String phone, String password, String role) {
        @Override public String toString() { return "Register[REDACTED]"; }
    }
    public record Login(String identifier, String password, String deviceSessionId) {
        @Override public String toString() { return "Login[REDACTED]"; }
    }
    public record LoginResult(String token, Instant expiresAt, User user) {
        @Override public String toString() { return "LoginResult[token=REDACTED]"; }
    }
    public record Session(Instant expiresAt, User user) { }
    public record Password(String currentPassword, String newPassword) {
        @Override public String toString() { return "Password[REDACTED]"; }
    }
}
