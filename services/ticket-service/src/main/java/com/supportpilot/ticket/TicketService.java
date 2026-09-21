package com.supportpilot.ticket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class TicketService {
    static final String TOPIC_CREATED = "ticket.created";

    private final TicketRepository repo;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public TicketService(TicketRepository repo, KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.repo = repo;
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @Transactional
    public UUID create(UUID tenantId, CreateTicketRequest req) {
        UUID id = UUID.randomUUID();
        repo.insert(id, tenantId, req);
        try {
            String json = mapper.writeValueAsString(
                    new Events.TicketCreated(id, tenantId, req.subject(), req.body()));
            // join() blocks until the broker acks; a failure rolls the DB insert back
            kafka.send(TOPIC_CREATED, id.toString(), json).join();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        return id;
    }
}