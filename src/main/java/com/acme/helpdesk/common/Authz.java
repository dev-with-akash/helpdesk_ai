package com.acme.helpdesk.common;

import org.springframework.security.core.Authentication;

public final class Authz {

    private Authz() {
    }

    public static boolean isStaff(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_AGENT") || a.getAuthority().equals("ROLE_ADMIN"));
    }
}
