package com.acme.helpdesk.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ToolContext;

import com.acme.helpdesk.ticket.Ticket;
import com.acme.helpdesk.ticket.TicketRepository;
import com.acme.helpdesk.ticket.TicketService;

@ExtendWith(MockitoExtension.class)
class HelpdeskToolsTest {

    @Mock
    TicketService tickets;
    @Mock
    TicketRepository repo;
    @InjectMocks
    HelpdeskTools tools;

    private static ToolContext ctx(String email) {
        return new ToolContext(Map.<String, Object>of(HelpdeskTools.USER_EMAIL, email));
    }

    @Test
    void createTicketUsesIdentityFromContextNotFromModel() {
        Ticket saved = new Ticket();
        saved.setId("T9");
        when(tickets.create("Title", "Desc", "john@acme.com")).thenReturn(saved);

        String result = tools.createTicket("Title", "Desc", ctx("john@acme.com"));

        assertThat(result).contains("T9");
        verify(tickets).create(eq("Title"), eq("Desc"), eq("john@acme.com"));
    }

    @Test
    void statusOfAnotherUsersTicketIsNotRevealed() {
        Ticket t = new Ticket();
        t.setId("T1");
        t.setRequesterEmail("jane@acme.com");
        when(repo.findById("T1")).thenReturn(Optional.of(t));

        assertThat(tools.getTicketStatus("T1", ctx("john@acme.com")))
                .isEqualTo("Ticket not found for this user.");
    }

    @Test
    void statusOfOwnTicketIsReturned() {
        Ticket t = new Ticket();
        t.setId("T1");
        t.setRequesterEmail("john@acme.com");
        when(repo.findById("T1")).thenReturn(Optional.of(t));

        assertThat(tools.getTicketStatus("T1", ctx("john@acme.com"))).startsWith("Status: NEW");
    }
}
