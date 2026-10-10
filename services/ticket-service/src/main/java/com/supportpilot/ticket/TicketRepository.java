package com.supportpilot.ticket;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public class TicketRepository{
    private final JdbcClient jdbc;

    public TicketRepository(JdbcClient jdbc){
        this.jdbc=jdbc;
    }

    public void insert(UUID id,UUID tenantId,CreateTicketRequest r){
        jdbc.sql("""
                INSERT INTO TICKETS(id,tenant_id,customer_email,subject,body)
                VALUES(:id,:tenantId,:email,:subject,:body)
                """)
                .param("id",id)
                .param("tenantId",tenantId)
                .param("email",r.customerEmail())
                .param("subject",r.subject())
                .param("body",r.body())
                .update();
    }

    public int applyClassification(Events.TicketClassified e){
        return jdbc.sql("""
                UPDATE tickets SET intent=:intent,priority=:priority,sentiment=:sentiment,classified_by=:classifiedBy,status='classified'
                WHERE id=:id AND tenant_id = :tenantId
                """)
                .param("intent",e.intent())
                .param("priority",e.priority())
                .param("sentiment",e.sentiment())
                .param("classifiedBy",e.classifiedBy())
                .param("id",e.ticketId())
                .param("tenantId",e.tenantId())
                .update();
    }

    public List<Ticket> findByTenant(UUID tenantId) {
        return jdbc.sql("""
                SELECT * FROM tickets WHERE tenant_id = :tenantId
                ORDER BY created_at DESC LIMIT 100""")
                .param("tenantId", tenantId)
                .query(Ticket.class)
                .list();
    }

    public int applyDraftReply(ReplyDraftedEvent e) {
        return jdbc.sql("""
                UPDATE tickets SET draft_reply = :draftReply, draft_sources = :sources
                WHERE id = :id AND tenant_id = :tenantId""")
                .param("draftReply", e.draftReply())
                .param("sources", String.join(", ", e.sources()))
                .param("id", e.ticketId())
                .param("tenantId", e.tenantId())
                .update();
    }
}