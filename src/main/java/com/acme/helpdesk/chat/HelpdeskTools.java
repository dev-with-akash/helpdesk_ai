package com.acme.helpdesk.chat;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.acme.helpdesk.ticket.Ticket;
import com.acme.helpdesk.ticket.TicketRepository;
import com.acme.helpdesk.ticket.TicketService;

/**
 * Tools the LLM may call. Keep the list SHORT (small local models get confused by many tools)
 * and SAFE: the caller's identity is taken from ToolContext (set server-side from the
 * authenticated user), never from arguments the model generates.
 */
@Component
public class HelpdeskTools {

    public static final String USER_EMAIL = "userEmail";

    private final TicketService tickets;
    private final TicketRepository repo;

    public HelpdeskTools(TicketService tickets, TicketRepository repo) {
        this.tickets = tickets;
        this.repo = repo;
    }

    @Tool(description = "Create a support ticket for the current user. Use ONLY after the knowledge base "
            + "has not resolved the issue, or when the user explicitly asks for a ticket.")
    public String createTicket(
            @ToolParam(description = "Short title, max 100 characters") String title,
            @ToolParam(description = "Detailed problem description, including what the user already tried") String description,
            ToolContext toolContext) {
        String email = emailFrom(toolContext);
        if (email == null) {
            return "Cannot create a ticket: the user could not be identified.";
        }
        Ticket t = tickets.create(truncate(title, 200), truncate(description, 4000), email);
        return "Ticket created with id " + t.getId();
    }

    @Tool(description = "Get the status of one of the current user's tickets by ticket id")
    public String getTicketStatus(
            @ToolParam(description = "The ticket id") String ticketId,
            ToolContext toolContext) {
        String email = emailFrom(toolContext);
        if (email == null || ticketId == null) {
            return "Ticket not found for this user.";
        }
        return repo.findById(ticketId.trim())
                .filter(t -> t.getRequesterEmail().equalsIgnoreCase(email))      // authorization check
                .map(t -> "Status: %s, priority: %s, category: %s, assigned group: %s".formatted(
                        t.getStatus(), t.getPriority(), t.getCategory(),
                        t.getAssignedGroup() == null ? "not yet assigned" : t.getAssignedGroup()))
                .orElse("Ticket not found for this user.");
    }

    private static String emailFrom(ToolContext ctx) {
        if (ctx == null || ctx.getContext() == null) {
            return null;
        }
        Object v = ctx.getContext().get(USER_EMAIL);
        return v == null ? null : v.toString();
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
