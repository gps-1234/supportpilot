package com.supportpilot.auth;

import java.util.UUID;

public record User(UUID id, UUID tenantId, String email, String passwordHash, String role) {}
