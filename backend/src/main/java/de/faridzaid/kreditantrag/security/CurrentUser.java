package de.faridzaid.kreditantrag.security;

import java.util.Set;

/** The authenticated user as the domain sees it, independent of how they logged in. */
public record CurrentUser(String username, Set<Role> roles) {

    public CurrentUser {
        roles = Set.copyOf(roles);
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }
}
