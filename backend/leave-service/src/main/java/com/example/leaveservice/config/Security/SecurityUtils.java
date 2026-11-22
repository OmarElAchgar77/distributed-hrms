package com.example.leaveservice.config.Security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static boolean hasRole(String role) {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) return false;

        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    public static boolean isHrAdmin()  { return hasRole("HR_ADMIN"); }
    public static boolean isManager()  { return hasRole("MANAGER"); }
    public static boolean isEmployee() { return hasRole("EMPLOYEE"); }
}