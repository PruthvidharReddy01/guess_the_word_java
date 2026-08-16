package com.guessword.controller;

import com.guessword.service.AdminService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/users")
    public ResponseEntity<?> users(HttpSession session) {
        try {
            return ResponseEntity.ok(admin.users(session));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/report/daily")
    public ResponseEntity<?> daily(
        @RequestParam(required = false) String date,
        HttpSession session
    ) {
        try {
            return ResponseEntity.ok(admin.daily(date, session));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/report/user/{userId}")
    public ResponseEntity<?> userReport(
        @PathVariable long userId,
        HttpSession session
    ) {
        try {
            return ResponseEntity.ok(admin.userReport(userId, session));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.status(404).body(Map.of("message", e.getMessage()));
        }
    }
}
