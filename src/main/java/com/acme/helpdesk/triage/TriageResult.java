package com.acme.helpdesk.triage;

import java.util.List;

import com.acme.helpdesk.ticket.Category;
import com.acme.helpdesk.ticket.Priority;

/** Structured output the LLM must produce. Spring AI turns this record into a JSON schema. */
public record TriageResult(
        Category category,
        Priority priority,
        String assignedGroup,
        String summary,
        List<String> suggestedSteps,
        double confidence) {
}
