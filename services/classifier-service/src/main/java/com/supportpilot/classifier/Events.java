package com.supportpilot.classifier;

import java.util.UUID;

public final class Events {
    private Events() {}

    public record TicketCreated(UUID ticketId, UUID tenantId, String subject, String body) {}

    public record TicketClassified(UUID ticketId, UUID tenantId, String intent,
                                   String priority, String sentiment, String classifiedBy) {}

    public record Classification(String intent, String priority, String sentiment) {}
}