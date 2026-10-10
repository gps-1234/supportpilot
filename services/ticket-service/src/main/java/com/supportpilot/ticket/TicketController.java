package com.supportpilot.ticket;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService service;
    private final TicketRepository repo;

    public TicketController(TicketService service, TicketRepository repo) {
        this.service = service;
        this.repo = repo;
    }

    private UUID tenantOf(Jwt jwt) {
        return UUID.fromString(jwt.getClaimAsString("tenant_id"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> create(@AuthenticationPrincipal Jwt jwt,
                                      @Valid @RequestBody CreateTicketRequest req) {
        return Map.of("ticketId", service.create(tenantOf(jwt), req), "status", "accepted");
    }

    @GetMapping
    public List<Ticket> list(@AuthenticationPrincipal Jwt jwt) {
        return repo.findByTenant(tenantOf(jwt));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> unknownTenant() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "unknown tenant"));
    }
}
