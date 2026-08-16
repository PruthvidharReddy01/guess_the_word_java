package com.guessword.controller;

import com.guessword.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String message = auth.register(body.get("username"), body.get("password"));

        if (message != null) {
            return ResponseEntity.badRequest().body(Map.of("message", message));
        }

        return ResponseEntity.status(201)
            .body(Map.of("message", "Registration successful."));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
        @RequestBody Map<String, String> body,
        HttpSession session
    ) {
        Map<String, Object> user =
            auth.login(body.get("username"), body.get("password"), session);

        if (user == null) {
            return ResponseEntity.status(401)
                .body(Map.of("message", "Invalid username or password."));
        }

        return ResponseEntity.ok(user);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpSession session) {
        session.invalidate();
        return Map.of("message", "Logged out successfully.");
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession session) {
        Map<String, Object> user = auth.getCurrentUser(session);

        if (user == null) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }

        return ResponseEntity.ok(Map.of(
            "authenticated", true,
            "id", user.get("id"),
            "username", user.get("username"),
            "role", user.get("role")
        ));
    }
}
