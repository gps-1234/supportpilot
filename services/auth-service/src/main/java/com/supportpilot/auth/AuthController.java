package com.supportpilot.auth;

import jakarta.validation.Valid;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UserRepository repo, PasswordEncoder encoder, JwtService jwt) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        String role = (req.role() == null || req.role().isBlank()) ? "agent" : req.role();
        UUID id = UUID.randomUUID();
        try {
            repo.insert(id, req.tenantId(), req.email(), encoder.encode(req.password()), role);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusExceptionWrapper(HttpStatus.CONFLICT, "email already registered");
        }
        return new AuthResponse(jwt.issue(id, req.tenantId(), role), req.tenantId(), role);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        User user = repo.findByEmail(req.email())
                .filter(u -> encoder.matches(req.password(), u.passwordHash()))
                .orElseThrow(() -> new ResponseStatusExceptionWrapper(HttpStatus.UNAUTHORIZED, "bad credentials"));
        return new AuthResponse(jwt.issue(user.id(), user.tenantId(), user.role()), user.tenantId(), user.role());
    }

    // small helper so we don't need a separate exception-handling class yet
    static class ResponseStatusExceptionWrapper extends org.springframework.web.server.ResponseStatusException {
        ResponseStatusExceptionWrapper(HttpStatus status, String reason) { super(status, reason); }
    }
}
