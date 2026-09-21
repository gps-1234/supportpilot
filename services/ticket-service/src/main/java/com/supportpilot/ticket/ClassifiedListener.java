package com.supportpilot.ticket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ClassifiedListener {
    private static final Logger log = LoggerFactory.getLogger(ClassifiedListener.class);

    private final TicketRepository repo;
    private final ObjectMapper mapper;

    public ClassifiedListener(TicketRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "ticket.classified")
    public void onClassified(String payload) throws JsonProcessingException {
        Events.TicketClassified e = mapper.readValue(payload, Events.TicketClassified.class);
        int rows = repo.applyClassification(e);
        log.info("ticket {} classified as {} ({} row updated)", e.ticketId(), e.intent(), rows);
    }
}