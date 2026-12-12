package com.briefready.security;

import java.security.Principal;

/** Authenticated caller resolved from a bearer token. */
public record UserPrincipal(Long id, String email, String displayName) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
