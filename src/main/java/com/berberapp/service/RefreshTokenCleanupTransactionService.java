package com.berberapp.service;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.repository.RefreshTokenRepository;
import com.berberapp.repository.UserRepository;

@Service
public class RefreshTokenCleanupTransactionService {
    private final RefreshTokenRepository tokens;
    private final UserRepository users;

    public RefreshTokenCleanupTransactionService(RefreshTokenRepository tokens, UserRepository users) {
        this.tokens = tokens;
        this.users = users;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int deleteFamily(UUID family, Instant cutoff) {
        var owners = tokens.findFamilyOwnerIds(family);
        if (owners.isEmpty()) return 0;
        if (owners.size() != 1) throw new IllegalStateException("Invalid token family ownership");
        Long owner = owners.get(0);
        if (users.findByIdForUpdate(owner).isEmpty()) return 0;
        // Recheck eligibility after acquiring the same user lock as rotation.
        return tokens.deleteExpiredFamily(family, owner, cutoff);
    }
}
