package com.guessword.controller;

import com.guessword.service.GameService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/game")
public class GameController {

    private final GameService game;

    public GameController(GameService game) {
        this.game = game;
    }

    @GetMapping("/today")
    public ResponseEntity<?> today(HttpSession session) {
        try {
            return ResponseEntity.ok(game.today(session));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(401).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/start")
    public ResponseEntity<?> start(HttpSession session) {
        try {
            return ResponseEntity.status(201).body(game.start(session));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(401).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/{gameId}/guess")
    public ResponseEntity<?> guess(
        @PathVariable long gameId,
        @RequestBody Map<String, String> body,
        HttpSession session
    ) {
        try {
            return ResponseEntity.ok(game.guess(gameId, body.get("guess"), session));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(401).body(Map.of("message", e.getMessage()));
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
