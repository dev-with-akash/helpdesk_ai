package com.acme.helpdesk.chat;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.acme.helpdesk.chat.dto.ChatReply;
import com.acme.helpdesk.chat.dto.ChatRequest;

import jakarta.validation.Valid;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    @PostMapping
    public ChatReply chat(@Valid @RequestBody ChatRequest req, Authentication auth) {
        String cid = conversationId(req);
        return new ChatReply(cid, service.reply(cid, auth.getName(), req.message()));
    }

    /** Server-Sent Events: tokens are streamed as the model produces them. */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@Valid @RequestBody ChatRequest req, Authentication auth) {
        return service.stream(conversationId(req), auth.getName(), req.message());
    }

    private static String conversationId(ChatRequest req) {
        return req.conversationId() != null ? req.conversationId() : UUID.randomUUID().toString();
    }
}
