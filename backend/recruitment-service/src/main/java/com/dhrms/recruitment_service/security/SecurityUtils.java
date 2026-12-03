package com.dhrms.recruitment_service.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Set;
import java.util.stream.Collectors;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    /** Utilisateur authentifié par un JWT, ou null (visiteur anonyme). */
    public static CurrentUser currentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwtAuth)) {
            return null;
        }
        Set<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .collect(Collectors.toSet());
        return new CurrentUser(jwtAuth.getToken().getSubject(), roles);
    }

    /** Vrai si l'appelant est HR_ADMIN ou MANAGER. */
    public static boolean isStaffNow() {
        CurrentUser user = currentUserOrNull();
        return user != null && user.isStaff();
    }
}