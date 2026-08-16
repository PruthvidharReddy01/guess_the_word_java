package com.guessword.config;

import com.guessword.service.PasswordService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final PasswordService passwords;

    private static final String[] WORDS = {
        "APPLE", "HOUSE", "PLANT", "CHAIR", "BREAD",
        "LIGHT", "WATER", "MOUSE", "WORLD", "TRAIN",
        "CLOUD", "RIVER", "STONE", "GREEN", "BLACK",
        "MUSIC", "PHONE", "TABLE", "SMILE", "GRAPE"
    };

    public DatabaseSeeder(JdbcTemplate jdbc, PasswordService passwords) {
        this.jdbc = jdbc;
        this.passwords = passwords;
    }

    @Override
    public void run(String... args) {
        Integer wordCount = jdbc.queryForObject("SELECT COUNT(*) FROM words", Integer.class);
        if (wordCount != null && wordCount == 0) {
            for (String word : WORDS) {
                jdbc.update("INSERT INTO words(word) VALUES (?)", word);
            }
        }

        Integer adminCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM users WHERE username = 'admin'",
            Integer.class
        );

        if (adminCount != null && adminCount == 0) {
            jdbc.update(
                "INSERT INTO users(username,password_hash,role) VALUES (?,?,?)",
                "admin",
                passwords.hash("Admin@123"),
                "ADMIN"
            );
        }
    }
}
