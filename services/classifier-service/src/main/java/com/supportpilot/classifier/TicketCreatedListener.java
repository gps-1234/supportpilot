package com.supportpilot.classifier;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class TicketCreatedListener {
    private static final Logger log = LoggerFactory.getLogger(TicketCreatedListener.class);

    private final OllamaClassifier llm;
    private final RuleClassifier rules;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public TicketCreatedListener(OllamaClassifier llm, RuleClassifier rules,
                                 KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.llm = llm;
        this.rules = rules;
        this.kafka = kafka;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "ticket.created")
    public void onCreated(String payload) throws Exception {
        Events.TicketCreated evt = mapper.readValue(payload, Events.TicketCreated.class);
        String text = evt.subject() + "\n" + evt.body();

        Events.Classification c;
        String by;
        try {
            c = llm.classify(text);
            by = "llm";
        } catch (Exception e) {   // never block the pipeline on the LLM
            log.warn("LLM unavailable or invalid ({}); falling back to rules", e.getMessage());
            c = rules.classify(text);
            by = "rules";
        }

        var out = new Events.TicketClassified(evt.ticketId(), evt.tenantId(),
                c.intent(), c.priority(), c.sentiment(), by);
        kafka.send("ticket.classified", evt.ticketId().toString(), mapper.writeValueAsString(out)).join();
        log.info("classified {} -> {} via {}", evt.ticketId(), c, by);
    }
}