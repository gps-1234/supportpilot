package com.supportpilot.auth;

import java.util.UUID;

public record AuthResponse(String token, UUID tenantId, String role) {}
