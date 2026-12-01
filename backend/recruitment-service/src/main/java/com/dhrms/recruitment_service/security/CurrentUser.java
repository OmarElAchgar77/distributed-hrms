package com.dhrms.recruitment_service.security;

import java.util.Set;

public record CurrentUser(String id, Set<String> roles) {

    public boolean isHrAdmin() {
        return roles.contains("HR_ADMIN");
    }

    public boolean isManager() {
        return roles.contains("MANAGER");
    }

    /** HR ou Manager : peuvent consulter les dossiers des autres. */
    public boolean isStaff() {
        return isHrAdmin() || isManager();
    }
}