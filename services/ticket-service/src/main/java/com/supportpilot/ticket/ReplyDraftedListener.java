package com.supportpilot.ticket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ReplyDraftedListener {
    private static final Logger log = LoggerFactory.getLogger(ReplyDraftedListener.class);
    private final TicketRepository repo;
    private final ObjectMapper mapper;

    public ReplyDraftedListener(TicketRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "ticket.reply.drafted")
    public void onReplyDrafted(String payload) throws Exception {
        ReplyDraftedEvent e = mapper.readValue(payload, ReplyDraftedEvent.class);
        int rows = repo.applyDraftReply(e);
        log.info("stored draft reply for ticket {} ({} row updated)", e.ticketId(), rows);
    }
}
