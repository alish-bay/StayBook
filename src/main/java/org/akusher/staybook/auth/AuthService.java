package org.akusher.staybook.auth;

import org.akusher.staybook.dto.UserResponseDto;
import org.akusher.staybook.user.repository.UserRepository;
import org.akusher.staybook.user.service.PasswordService;
import org.akusher.staybook.user.service.UserService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {
    public record LoginResponse(String token, UserResponseDto user) {}
    public record Account(Long id, String role) {}

    private final SecureRandom random = new SecureRandom();
    private final PasswordService passwords;
    private final UserRepository users;
    private final UserService userService;
    private final JdbcTemplate db;

    public AuthService(UserRepository users, UserService userService, PasswordService passwords,
                       @Qualifier("userDataSource") DataSource source) {
        this.passwords = passwords;
        this.users = users;
        this.userService = userService;
        this.db = new JdbcTemplate(source);
    }

    public void initializeAccount(String email, String role, String password) {
        if (!password.isBlank()) {
            db.update("""
                    UPDATE users SET password_hash = ?
                    WHERE email = ? AND role = ? AND password_hash IS NULL
                    """, passwords.hash(password), email, role);
        }
    }

    @Transactional("userTransactionManager")
    public LoginResponse login(String email, String password) {
        var user = users.findByEmail(email.strip().toLowerCase(Locale.ROOT)).orElse(null);
        String hash = user == null ? null : user.getPasswordHash();
        if (!passwords.matches(password, hash)) {
            throw new BadCredentialsException("Invalid email or password");
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        db.update("DELETE FROM access_tokens WHERE expires_at <= now()");
        db.update("INSERT INTO access_tokens VALUES (?, ?, now() + interval '12 hours')", digest(token), user.getId());
        return new LoginResponse(token, userService.mapToResponse(user));
    }

    public Optional<Account> authenticate(String token) {
        return db.query("""
                SELECT u.id, u.role FROM users u JOIN access_tokens t ON t.user_id = u.id
                WHERE token_hash = ? AND expires_at > now()
                """, (rs, row) -> new Account(rs.getLong("id"), rs.getString("role")), digest(token))
                .stream().findFirst();
    }

    public void logout(String token) {
        db.update("DELETE FROM access_tokens WHERE token_hash = ?", digest(token));
    }

    private String digest(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
