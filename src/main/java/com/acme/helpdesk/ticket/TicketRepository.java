package com.acme.helpdesk.ticket;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TicketRepository extends MongoRepository<Ticket, String> {

    List<Ticket> findByRequesterEmailIgnoreCaseOrderByCreatedAtDesc(String requesterEmail);

    Page<Ticket> findByStatus(TicketStatus status, Pageable pageable);
}
