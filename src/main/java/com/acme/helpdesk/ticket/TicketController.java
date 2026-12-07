package com.acme.helpdesk.ticket;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.acme.helpdesk.common.Authz;
import com.acme.helpdesk.ticket.dto.CreateTicketRequest;
import com.acme.helpdesk.ticket.dto.UpdateStatusRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Ticket create(@Valid @RequestBody CreateTicketRequest r, Authentication auth) {
        return service.create(r.title(), r.description(), auth.getName());
    }

    @GetMapping("/mine")
    public List<Ticket> mine(Authentication auth) {
        return service.mine(auth.getName());
    }

    @GetMapping("/{id}")
    public Ticket get(@PathVariable String id, Authentication auth) {
        return service.getForUser(id, auth.getName(), Authz.isStaff(auth));
    }

    /** AGENT / ADMIN only (enforced in SecurityConfig). */
    @GetMapping
    public PagedModel<Ticket> list(@RequestParam(required = false) TicketStatus status, Pageable pageable) {
        return new PagedModel<>(service.list(status, pageable));
    }

    /** AGENT / ADMIN only (enforced in SecurityConfig). */
    @PatchMapping("/{id}/status")
    public Ticket updateStatus(@PathVariable String id, @Valid @RequestBody UpdateStatusRequest r) {
        return service.updateStatus(id, r.status());
    }
}
