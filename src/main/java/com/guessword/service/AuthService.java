package com.guessword.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Pattern PASSWORD_PATTERN =
        Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)(?=.*[$%*&]).{5,}$");

    private final JdbcTemplate jdbc;
    private final PasswordService passwords;

    public AuthService(JdbcTemplate jdbc, PasswordService passwords) {
        this.jdbc = jdbc;
        this.passwords = passwords;
    }

    public String register(String username, String password) {
        if (username == null) username = "";
        if (password == null) password = "";

        if (username.length() < 5 || username.chars().noneMatch(Character::isLetter)) {
            return "Username must contain at least 5 characters and letters.";
        }

        if (!PASSWORD_PATTERN.matcher(password).matches()) {
            return "Password must be at least 5 characters and contain a letter, number, and one of $, %, *, &.";
        }

        Integer exists = jdbc.queryForObject(
            "SELECT COUNT(*) FROM users WHERE username = ?",
            Integer.class,
            username
        );

        if (exists != null && exists > 0) {
            return "Username already exists.";
        }

        jdbc.update(
            "INSERT INTO users(username,password_hash,role) VALUES (?,?,?)",
            username,
            passwords.hash(password),
            "PLAYER"
        );

        return null;
    }

    public Map<String, Object> login(String username, String password, HttpSession session) {
        var rows = jdbc.queryForList(
            "SELECT id, username, password_hash, role FROM users WHERE username = ?",
            username
        );

        if (rows.isEmpty() || !passwords.matches(password, (String) rows.get(0).get("password_hash"))) {
            return null;
        }

        Map<String, Object> user = new HashMap<>();
        user.put("id", ((Number) rows.get(0).get("id")).longValue());
        user.put("username", rows.get(0).get("username"));
        user.put("role", rows.get(0).get("role"));

        session.setAttribute("userId", ((Number) rows.get(0).get("id")).longValue());
        return user;
    }

    public Map<String, Object> getCurrentUser(HttpSession session) {
        Object id = session.getAttribute("userId");
        if (id == null) return null;

        var rows = jdbc.queryForList(
            "SELECT id, username, role FROM users WHERE id = ?",
            id
        );

        if (rows.isEmpty()) return null;

        Map<String, Object> user = new HashMap<>();
        user.put("id", ((Number) rows.get(0).get("id")).longValue());
        user.put("username", rows.get(0).get("username"));
        user.put("role", rows.get(0).get("role"));
        return user;
    }
}
