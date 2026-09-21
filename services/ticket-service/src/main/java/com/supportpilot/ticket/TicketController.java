package com.supportpilot.ticket;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    // X-Tenant-Id is a placeholder; Phase 2 replaces it with a tenant claim from a JWT.
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> create(@RequestHeader("X-Tenant-Id") UUID tenantId,
                                      @Valid @RequestBody CreateTicketRequest req) {
        return Map.of("ticketId", service.create(tenantId, req), "status", "accepted");
    }

    @GetMapping
    public List<Ticket> list(@RequestHeader("X-Tenant-Id") UUID tenantId) {
        return repo.findByTenant(tenantId);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> unknownTenant() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "unknown tenant"));
    }
}