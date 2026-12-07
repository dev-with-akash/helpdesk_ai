package com.acme.helpdesk.ticket.dto;

import com.acme.helpdesk.ticket.TicketStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull TicketStatus status) {
}
