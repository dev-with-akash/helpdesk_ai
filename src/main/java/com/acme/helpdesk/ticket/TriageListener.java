package com.acme.helpdesk.ticket;

import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.acme.helpdesk.triage.TriageResult;
import com.acme.helpdesk.triage.TriageService;

/**
 * Runs AI triage off the request thread so ticket creation never waits on the LLM.
 * AI is an assistant, not a gatekeeper: any failure leaves the ticket in NEEDS_MANUAL_TRIAGE.
 */
@Component
public class TriageListener {

    private static final Logger log = LoggerFactory.getLogger(TriageListener.class);

    private final TicketRepository repo;
    private final TriageService triage;
    private final double minConfidence;

    public TriageListener(TicketRepository repo, TriageService triage,
                          @Value("${helpdesk.triage.min-confidence:0.5}") double minConfidence) {
        this.repo = repo;
        this.triage = triage;
        this.minConfidence = minConfidence;
    }

    @Async("triageExecutor")
    @EventListener
    public void onTicketCreated(TicketCreatedEvent event) {
        repo.findById(event.ticketId()).ifPresent(t -> {
            try {
                TriageResult r = triage.triage(t.getTitle(), t.getDescription());
                t.setCategory(r.category());
                t.setPriority(r.priority());
                t.setAssignedGroup(r.assignedGroup());
                t.setAiSummary(r.summary());
                t.setSuggestedSteps(r.suggestedSteps() == null ? new ArrayList<>() : r.suggestedSteps());
                t.setAiConfidence(r.confidence());
                t.setStatus(r.confidence() < minConfidence
                        ? TicketStatus.NEEDS_MANUAL_TRIAGE
                        : TicketStatus.TRIAGED);
                log.info("Ticket {} triaged: {} / {} (confidence {})",
                        t.getId(), r.category(), r.priority(), r.confidence());
            } catch (Exception ex) {
                log.warn("Triage failed for ticket {}", t.getId(), ex);
                t.setStatus(TicketStatus.NEEDS_MANUAL_TRIAGE);
            }
            repo.save(t);
        });
    }
}
