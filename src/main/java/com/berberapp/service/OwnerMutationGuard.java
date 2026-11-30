package com.berberapp.service;

import java.util.Objects;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.core.context.SecurityContextHolder;
import com.berberapp.entity.User;
import com.berberapp.repository.UserRepository;
import com.berberapp.security.AuthenticatedUserPrincipal;
import com.berberapp.exception.UnauthorizedException;

/** Revalidates the HTTP actor inside the existing write transaction. */
final class OwnerMutationGuard {
    private OwnerMutationGuard() {}

    static User lockAndValidate(User owner, UserRepository users,
                                EntityManager entityManager) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        // Existing trusted internal service calls do not carry an HTTP principal.
        if (authentication == null) {
            return owner;
        }
        if (!authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)
                || !Objects.equals(principal.getUserId(), owner.getId())
                || !Objects.equals(principal.getUsername(), owner.getEmail())) {
            throw invalidSession();
        }
        User locked = users.findByIdForUpdate(owner.getId())
                .orElseThrow(OwnerMutationGuard::invalidSession);
        // The owner may already be present in the persistence context.
        entityManager.refresh(locked, LockModeType.PESSIMISTIC_WRITE);
        if (!locked.isActive() || !"BARBER_OWNER".equals(locked.getRole())
                || !Objects.equals(principal.getUsername(), locked.getEmail())
                || principal.getTokenVersion() != locked.getTokenVersion()) {
            throw invalidSession();
        }
        return locked;
    }

    private static UnauthorizedException invalidSession() {
        return new UnauthorizedException("INVALID_ACCESS_TOKEN", "Gecersiz oturum.");
    }
}
