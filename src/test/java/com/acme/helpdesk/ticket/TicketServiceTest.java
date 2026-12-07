package com.acme.helpdesk.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    TicketRepository repo;
    @Mock
    ApplicationEventPublisher events;
    @InjectMocks
    TicketService service;

    @Test
    void createSavesTicketAndPublishesEventForAsyncTriage() {
        when(repo.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId("T1");
            return t;
        });

        Ticket t = service.create("VPN down", "Cannot connect", "john@acme.com");

        assertThat(t.getId()).isEqualTo("T1");
        assertThat(t.getStatus()).isEqualTo(TicketStatus.NEW);
        assertThat(t.getRequesterEmail()).isEqualTo("john@acme.com");
        verify(events).publishEvent(new TicketCreatedEvent("T1"));
    }

    @Test
    void userCannotReadSomeoneElsesTicket() {
        Ticket t = new Ticket();
        t.setId("T1");
        t.setRequesterEmail("jane@acme.com");
        when(repo.findById("T1")).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> service.getForUser("T1", "john@acme.com", false))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void staffCanReadAnyTicket() {
        Ticket t = new Ticket();
        t.setId("T1");
        t.setRequesterEmail("jane@acme.com");
        when(repo.findById("T1")).thenReturn(Optional.of(t));

        assertThat(service.getForUser("T1", "agent@acme.com", true)).isSameAs(t);
    }
}
