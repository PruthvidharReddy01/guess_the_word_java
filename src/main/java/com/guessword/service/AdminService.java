package com.guessword.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class AdminService {

    private final JdbcTemplate jdbc;

    public AdminService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private void requireAdmin(HttpSession session) {
        Object id = session.getAttribute("userId");
        if (id == null) throw new IllegalStateException("Admin access required.");

        String role = jdbc.queryForObject(
            "SELECT role FROM users WHERE id = ?",
            String.class,
            id
        );

        if (!"ADMIN".equals(role)) {
            throw new IllegalStateException("Admin access required.");
        }
    }

    public List<Map<String, Object>> users(HttpSession session) {
        requireAdmin(session);

        return jdbc.queryForList(
            "SELECT id, username FROM users WHERE role = 'PLAYER' ORDER BY username"
        );
    }

    public Map<String, Object> daily(String date, HttpSession session) {
        requireAdmin(session);

        LocalDate selected;
        try {
            selected = date == null || date.isBlank()
                ? LocalDate.now()
                : LocalDate.parse(date);
        } catch (Exception e) {
            throw new IllegalArgumentException("Date must use YYYY-MM-DD.");
        }

        String selectedDate = selected.toString();

        Integer usersCount = jdbc.queryForObject(
            "SELECT COUNT(DISTINCT user_id) FROM games WHERE played_date = ?",
            Integer.class,
            selectedDate
        );

        Integer correctGuesses = jdbc.queryForObject(
            "SELECT COUNT(*) FROM games WHERE played_date = ? AND won = 1",
            Integer.class,
            selectedDate
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", selectedDate);
        result.put("usersCount", usersCount == null ? 0 : usersCount);
        result.put("correctGuesses", correctGuesses == null ? 0 : correctGuesses);
        return result;
    }

    public Map<String, Object> userReport(long userId, HttpSession session) {
        requireAdmin(session);

        List<Map<String, Object>> userRows = jdbc.queryForList(
            "SELECT id, username FROM users WHERE id = ? AND role = 'PLAYER'",
            userId
        );

        if (userRows.isEmpty()) throw new NoSuchElementException("Player not found.");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("username", userRows.get(0).get("username"));

        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT played_date AS date, COUNT(id) AS wordsTried, " +
            "SUM(CASE WHEN won = 1 THEN 1 ELSE 0 END) AS correctGuesses " +
            "FROM games WHERE user_id = ? GROUP BY played_date ORDER BY played_date DESC",
            userId
        );

        List<Map<String, Object>> cleaned = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", row.get("date"));
            item.put("wordsTried", ((Number) row.get("wordsTried")).intValue());
            Number correct = (Number) row.get("correctGuesses");
            item.put("correctGuesses", correct == null ? 0 : correct.intValue());
            cleaned.add(item);
        }

        result.put("rows", cleaned);
        return result;
    }
}
