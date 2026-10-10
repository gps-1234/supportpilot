package com.supportpilot.ticket;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Ticket(UUID id, UUID tenantId, String customerEmail, String subject, String body,
                     String status, String intent, String priority, String sentiment,
                     String classifiedBy, String draftReply, String draftSources,
                     OffsetDateTime createdAt) {}
