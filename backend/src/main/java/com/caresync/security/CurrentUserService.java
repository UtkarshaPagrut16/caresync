package com.caresync.security;

import com.caresync.entity.Role;
import com.caresync.exception.UnauthorizedException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Gives services easy access to "who is calling this API?".
 * Used for data-level rules, e.g. a doctor may only see their own appointments.
 */
@Component
public class CurrentUserService {

    public UserPrincipal get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedException("Authentication is required. Please log in and try again.");
        }
        return principal;
    }

    public boolean isDoctor() {
        return get().getRole() == Role.DOCTOR;
    }

    public boolean isAdmin() {
        return get().getRole() == Role.ADMIN;
    }

    /** For DOCTOR users: the linked doctor profile id. Fails clearly if the account is not linked. */
    public Long requireDoctorId() {
        Long doctorId = get().getDoctorId();
        if (doctorId == null) {
            throw new AccessDeniedException(
                    "Your doctor account is not linked to a doctor profile. Ask the administrator to link it.");
        }
        return doctorId;
    }
}
