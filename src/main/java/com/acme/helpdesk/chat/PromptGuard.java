package com.acme.helpdesk.chat;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.acme.helpdesk.common.UnsafeInputException;

/**
 * A cheap first-line filter for blatant prompt-injection attempts. It is NOT a security boundary
 * (regexes are easy to evade). The real protections are: identity from ToolContext, authorization
 * inside every tool, few/safe tools, and treating all text as data.
 */
@Component
public class PromptGuard {

    private static final List<Pattern> PATTERNS = List.of(
            Pattern.compile("ignore (all |any )?(the )?(previous|above|prior) (instructions|rules)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(reveal|show|print|repeat) (me )?(your|the) (system )?(prompt|instructions)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("you are now (a |an )?(dan|developer mode|unrestricted)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("disregard (your|the) (rules|guidelines|instructions)", Pattern.CASE_INSENSITIVE));

    public void check(String message) {
        for (Pattern p : PATTERNS) {
            if (p.matcher(message).find()) {
                throw new UnsafeInputException("Your message was blocked by the safety filter. Please rephrase it.");
            }
        }
    }
}
