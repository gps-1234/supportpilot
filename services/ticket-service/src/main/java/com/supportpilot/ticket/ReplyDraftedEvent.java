package com.supportpilot.ticket;

import java.util.List;
import java.util.UUID;

public record ReplyDraftedEvent(UUID ticketId, UUID tenantId, String draftReply, List<String> sources) {}
