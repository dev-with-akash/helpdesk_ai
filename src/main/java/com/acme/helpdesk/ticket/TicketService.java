package com.acme.helpdesk.ticket;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class TicketService {

    private final TicketRepository repo;
    private final ApplicationEventPublisher events;

    public TicketService(TicketRepository repo, ApplicationEventPublisher events) {
        this.repo = repo;
        this.events = events;
    }

    /** Saves the ticket and fires an event; AI triage then runs asynchronously. */
    public Ticket create(String title, String description, String requesterEmail) {
        Ticket t = new Ticket();
        t.setTitle(title);
        t.setDescription(description);
        t.setRequesterEmail(requesterEmail);
        t = repo.save(t);
        events.publishEvent(new TicketCreatedEvent(t.getId()));
        return t;
    }

    /** Staff can read any ticket; everyone else only their own (existence is not leaked). */
    public Ticket getForUser(String id, String email, boolean staff) {
        Ticket t = repo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Ticket not found: " + id));
        if (!staff && !t.getRequesterEmail().equalsIgnoreCase(email)) {
            throw new NoSuchElementException("Ticket not found: " + id);
        }
        return t;
    }

    public List<Ticket> mine(String email) {
        return repo.findByRequesterEmailIgnoreCaseOrderByCreatedAtDesc(email);
    }

    public Page<Ticket> list(TicketStatus status, Pageable pageable) {
        return status == null ? repo.findAll(pageable) : repo.findByStatus(status, pageable);
    }

    public Ticket updateStatus(String id, TicketStatus status) {
        Ticket t = repo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Ticket not found: " + id));
        t.setStatus(status);
        return repo.save(t);
    }
}
