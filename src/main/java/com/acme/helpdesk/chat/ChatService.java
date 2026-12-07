package com.acme.helpdesk.chat;

import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.acme.helpdesk.common.AiUnavailableException;

import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatClient chat;
    private final PromptGuard guard;

    public ChatService(@Qualifier("supportChatClient") ChatClient chat, PromptGuard guard) {
        this.chat = chat;
        this.guard = guard;
    }

    public String reply(String conversationId, String userEmail, String message) {
        guard.check(message);
        try {
            return chat.prompt()
                    .user(message)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, memoryKey(userEmail, conversationId)))
                    .toolContext(Map.of(HelpdeskTools.USER_EMAIL, userEmail))
                    .call()
                    .content();
        } catch (RuntimeException e) {
            log.error("Chat call failed", e);
            throw new AiUnavailableException("Chat model call failed", e);
        }
    }

    public Flux<String> stream(String conversationId, String userEmail, String message) {
        guard.check(message);
        return chat.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, memoryKey(userEmail, conversationId)))
                .toolContext(Map.of(HelpdeskTools.USER_EMAIL, userEmail))
                .stream()
                .content()
                .onErrorResume(e -> {
                    log.error("Chat stream failed", e);
                    return Flux.just("[The assistant is temporarily unavailable. Please try again.]");
                });
    }

    /** Scope memory to the user so one user can never read another user's conversation by guessing an id. */
    private static String memoryKey(String userEmail, String conversationId) {
        return userEmail.toLowerCase(Locale.ROOT) + "::" + conversationId;
    }
}
