package com.abhishek.banking;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JdbcTemplate jdbc;
    private final JwtService jwt;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthController(JdbcTemplate jdbc, JwtService jwt) {
        this.jdbc = jdbc;
        this.jwt = jwt;
    }

    public record RegisterRequest(String username, String password, String accountId) {
    }

    public record LoginRequest(String username, String password) {
    }

    @PostMapping("/register")
    public Map<String, String> register(@RequestBody RegisterRequest request) {
        String hash = encoder.encode(request.password());
        jdbc.update(
                "INSERT INTO users (username, password_hash, account_id) VALUES (?, ?, ?)",
                request.username(), hash, request.accountId());
        return Map.of("username", request.username(), "accountId", request.accountId());
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginRequest request) {
        try {
            Map<String, Object> user = jdbc.queryForMap(
                    "SELECT password_hash, account_id FROM users WHERE username = ?",
                    request.username());
            String hash = (String) user.get("password_hash");
            if (!encoder.matches(request.password(), hash)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
            }
            String accountId = (String) user.get("account_id");
            String token = jwt.createToken(request.username(), accountId);
            return Map.of("token", token, "accountId", accountId);
        } catch (EmptyResultDataAccessException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
    }
}
