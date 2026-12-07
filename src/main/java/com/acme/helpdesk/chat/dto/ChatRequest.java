package com.acme.helpdesk.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @NotBlank @Size(max = 2000) String message,
        @Pattern(regexp = "^[A-Za-z0-9-]{1,64}$", message = "must be 1-64 letters, digits or dashes")
        String conversationId) {
}
