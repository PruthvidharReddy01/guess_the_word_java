package com.guessword.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class GameService {

    private final JdbcTemplate jdbc;

    public GameService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private Long playerId(HttpSession session) {
        Object id = session.getAttribute("userId");
        if (id == null) return null;

        String role = jdbc.queryForObject(
            "SELECT role FROM users WHERE id = ?",
            String.class,
            id
        );

        return "PLAYER".equals(role) ? ((Number) id).longValue() : null;
    }

    public Map<String, Object> today(HttpSession session) {
        Long userId = playerId(session);
        if (userId == null) throw new IllegalStateException("Player login required.");

        String today = LocalDate.now().toString();

        List<Map<String, Object>> games = jdbc.queryForList(
            "SELECT id FROM games WHERE user_id = ? AND played_date = ? ORDER BY id DESC",
            userId, today
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gamesPlayed", games.size());
        result.put("gamesRemaining", Math.max(0, 3 - games.size()));

        Long activeId = null;
        for (Map<String, Object> game : games) {
            Long id = ((Number) game.get("id")).longValue();
            Integer completed = jdbc.queryForObject(
                "SELECT completed FROM games WHERE id = ?",
                Integer.class,
                id
            );
            if (completed != null && completed == 0) {
                activeId = id;
                break;
            }
        }

        result.put("activeGame", activeId == null ? null : serializeGame(activeId));
        return result;
    }

    public Map<String, Object> start(HttpSession session) {
        Long userId = playerId(session);
        if (userId == null) throw new IllegalStateException("Player login required.");

        String today = LocalDate.now().toString();

        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM games WHERE user_id = ? AND played_date = ?",
            Integer.class,
            userId, today
        );

        if (count != null && count >= 3) {
            throw new IllegalArgumentException("You have reached the maximum of 3 words for today.");
        }

        List<Map<String, Object>> active = jdbc.queryForList(
            "SELECT id FROM games WHERE user_id = ? AND played_date = ? AND completed = 0 ORDER BY id LIMIT 1",
            userId, today
        );

        if (!active.isEmpty()) {
            return serializeGame(((Number) active.get(0).get("id")).longValue());
        }

        List<Map<String, Object>> words = jdbc.queryForList("SELECT id FROM words");
        if (words.isEmpty()) {
            throw new IllegalStateException("No words are configured in the database.");
        }

        Map<String, Object> selected = words.get(new Random().nextInt(words.size()));
        long wordId = ((Number) selected.get("id")).longValue();

        jdbc.update(
            "INSERT INTO games(user_id,word_id,played_date,guesses_count,won,completed,created_at) VALUES (?,?,?,?,?,?,?)",
            userId, wordId, today, 0, 0, 0,
            OffsetDateTime.now(ZoneOffset.UTC).toString()
        );

        long gameId = jdbc.queryForObject("SELECT last_insert_rowid()", Long.class);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", gameId);
        result.put("guesses", new ArrayList<>());
        result.put("guessesCount", 0);
        result.put("won", false);
        result.put("completed", false);
        return result;
    }

    public Map<String, Object> guess(long gameId, String value, HttpSession session) {
        Long userId = playerId(session);
        if (userId == null) throw new IllegalStateException("Player login required.");

        List<Map<String, Object>> games = jdbc.queryForList(
            "SELECT g.id, g.guesses_count, g.completed, g.won, w.word " +
            "FROM games g JOIN words w ON g.word_id = w.id " +
            "WHERE g.id = ? AND g.user_id = ?",
            gameId, userId
        );

        if (games.isEmpty()) throw new NoSuchElementException("Game not found.");

        Map<String, Object> game = games.get(0);
        boolean completed = ((Number) game.get("completed")).intValue() != 0;
        if (completed) throw new IllegalArgumentException("This game has already ended.");

        value = value == null ? "" : value.toUpperCase();

        if (value.length() != 5 || !value.matches("[A-Z]{5}")) {
            throw new IllegalArgumentException("Guess must contain exactly 5 letters.");
        }

        int guessesCount = ((Number) game.get("guesses_count")).intValue();
        if (guessesCount >= 5) {
            throw new IllegalArgumentException("You have used all 5 guesses.");
        }

        guessesCount++;

        String target = (String) game.get("word");
        List<String> statuses = evaluateGuess(target, value);

        jdbc.update(
            "INSERT INTO guesses(game_id,guess,guess_number) VALUES (?,?,?)",
            gameId, value, guessesCount
        );

        boolean won = value.equals(target);
        boolean ended = won || guessesCount >= 5;
        String message;

        if (won) {
            message = "Congratulations! You guessed the word!";
        } else if (guessesCount >= 5) {
            message = "Better luck next time!";
        } else {
            message = "Try again!";
        }

        jdbc.update(
            "UPDATE games SET guesses_count = ?, won = ?, completed = ? WHERE id = ?",
            guessesCount, won ? 1 : 0, ended ? 1 : 0, gameId
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("guess", value);
        result.put("guessNumber", guessesCount);
        result.put("statuses", statuses);
        result.put("guessesCount", guessesCount);
        result.put("won", won);
        result.put("completed", ended);
        result.put("message", message);
        return result;
    }

    private Map<String, Object> serializeGame(long gameId) {
        List<Map<String, Object>> games = jdbc.queryForList(
            "SELECT g.id, g.guesses_count, g.won, g.completed, w.word " +
            "FROM games g JOIN words w ON g.word_id = w.id WHERE g.id = ?",
            gameId
        );

        Map<String, Object> game = games.get(0);
        String target = (String) game.get("word");

        List<Map<String, Object>> storedGuesses = jdbc.queryForList(
            "SELECT guess, guess_number FROM guesses WHERE game_id = ? ORDER BY guess_number",
            gameId
        );

        List<Map<String, Object>> guesses = new ArrayList<>();

        for (Map<String, Object> row : storedGuesses) {
            Map<String, Object> guess = new LinkedHashMap<>();
            String value = (String) row.get("guess");
            guess.put("guess", value);
            guess.put("guessNumber", ((Number) row.get("guess_number")).intValue());
            guess.put("statuses", evaluateGuess(target, value));
            guesses.add(guess);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", ((Number) game.get("id")).longValue());
        result.put("guesses", guesses);
        result.put("guessesCount", ((Number) game.get("guesses_count")).intValue());
        result.put("won", ((Number) game.get("won")).intValue() != 0);
        result.put("completed", ((Number) game.get("completed")).intValue() != 0);
        return result;
    }

    private List<String> evaluateGuess(String target, String guess) {
        List<String> result = new ArrayList<>(Arrays.asList(
            "grey", "grey", "grey", "grey", "grey"
        ));

        Map<Character, Integer> remaining = new HashMap<>();

        for (int i = 0; i < 5; i++) {
            if (guess.charAt(i) == target.charAt(i)) {
                result.set(i, "green");
            } else {
                char c = target.charAt(i);
                remaining.put(c, remaining.getOrDefault(c, 0) + 1);
            }
        }

        for (int i = 0; i < 5; i++) {
            if ("green".equals(result.get(i))) continue;

            char c = guess.charAt(i);
            int count = remaining.getOrDefault(c, 0);

            if (count > 0) {
                result.set(i, "orange");
                remaining.put(c, count - 1);
            }
        }

        return result;
    }
}
