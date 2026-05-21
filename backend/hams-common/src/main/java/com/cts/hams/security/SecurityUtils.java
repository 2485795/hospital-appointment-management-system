package com.cts.hams.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Utility for retrieving the authenticated principal and enforcing
 * resource-ownership checks. Use this everywhere a controller / service
 * acts on data belonging to a specific user — role checks alone are NOT
 * enough (otherwise patient A could read patient B's records).
 */
public final class SecurityUtils {

    public static final String ROLE_ADMIN   = "ROLE_ADMIN";
    public static final String ROLE_DOCTOR  = "ROLE_DOCTOR";
    public static final String ROLE_PATIENT = "ROLE_PATIENT";

    private SecurityUtils() {}

    /** @return the authenticated userId from the SecurityContext, or null if anonymous. */
    public static Integer currentUserIdOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        try {
            return Integer.parseInt(auth.getName());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static Integer currentUserId() {
        Integer id = currentUserIdOrNull();
        if (id == null) {
            throw new AccessDeniedException("No authenticated user in context");
        }
        return id;
    }

    public static Long currentUserIdLong() {
        return currentUserId().longValue();
    }

    public static boolean hasRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        for (GrantedAuthority ga : auth.getAuthorities()) {
            if (role.equals(ga.getAuthority())) return true;
        }
        return false;
    }

    public static boolean isAdmin()   { return hasRole(ROLE_ADMIN); }
    public static boolean isDoctor()  { return hasRole(ROLE_DOCTOR); }
    public static boolean isPatient() { return hasRole(ROLE_PATIENT); }

    /**
     * Throws AccessDeniedException unless the current user owns the resource
     * (id == currentUserId) OR the current user is an ADMIN.
     */
    public static void assertSelfOrAdmin(Integer ownerUserId) {
        if (ownerUserId == null) {
            throw new AccessDeniedException("Owner id is null");
        }
        if (isAdmin()) return;
        if (!ownerUserId.equals(currentUserIdOrNull())) {
            throw new AccessDeniedException(
                    "You are not allowed to access this resource");
        }
    }

    public static void assertSelfOrAdmin(Long ownerUserId) {
        if (ownerUserId == null) {
            throw new AccessDeniedException("Owner id is null");
        }
        if (isAdmin()) return;
        Integer me = currentUserIdOrNull();
        if (me == null || ownerUserId.longValue() != me.longValue()) {
            throw new AccessDeniedException(
                    "You are not allowed to access this resource");
        }
    }

    /**
     * For doctor-only endpoints. The "doctorId" parameter on slots /
     * appointments / medical-history is the doctor-profile primary key,
     * NOT the JWT user id — those identifiers live in different services.
     * So we only enforce the role here; per-resource ownership is enforced
     * where the data lives (e.g. slot.heldByPatientId comparison).
     */
    public static void assertDoctorSelfOrAdmin(Integer doctorId) {
        if (isAdmin()) return;
        if (!isDoctor()) {
            throw new AccessDeniedException("Doctor role required");
        }
        // Trust the role check; downstream services apply their own
        // ownership rules.
    }
}
