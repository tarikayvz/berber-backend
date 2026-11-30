package com.berberapp.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.berberapp.entity.RefreshToken;

import jakarta.persistence.LockModeType;

@Repository
public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    // ==========================================
    // TOKEN LOOKUP
    // ==========================================

    Optional<RefreshToken> findByTokenHash(
        String tokenHash
    );

    boolean existsByTokenHash(
        String tokenHash
    );

    @Query("""
        SELECT rt.user.id
        FROM RefreshToken rt
        WHERE rt.tokenHash = :tokenHash
        """)
    Optional<Long> findUserIdByTokenHash(
        @Param("tokenHash") String tokenHash
    );

    // ==========================================
    // TOKEN LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT rt
        FROM RefreshToken rt
        WHERE rt.tokenHash = :tokenHash
        """)
    Optional<RefreshToken> findByTokenHashForUpdate(
        @Param("tokenHash") String tokenHash
    );

    // ==========================================
    // TOKEN FAMILY
    // ==========================================

    List<RefreshToken> findAllByFamilyIdOrderByIdAsc(
        UUID familyId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT rt
        FROM RefreshToken rt
        WHERE rt.familyId = :familyId
        ORDER BY rt.id ASC
        """)
    List<RefreshToken> findFamilyForUpdate(
        @Param("familyId") UUID familyId
    );

    // ==========================================
    // USER TOKENS
    // ==========================================

    List<RefreshToken> findAllByUser_IdOrderByIdAsc(
        Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT rt
        FROM RefreshToken rt
        WHERE rt.user.id = :userId
          AND rt.revokedAt IS NULL
        ORDER BY rt.id ASC
        """)
    List<RefreshToken> findUnrevokedUserTokensForUpdate(
        @Param("userId") Long userId
    );

    // ==========================================
    // ACTIVE TOKENS
    // ==========================================

    @Query("""
        SELECT rt
        FROM RefreshToken rt
        WHERE rt.user.id = :userId
          AND rt.usedAt IS NULL
          AND rt.revokedAt IS NULL
          AND rt.createdAt <= :now
          AND rt.expiresAt > :now
        ORDER BY rt.id ASC
        """)
    List<RefreshToken> findActiveUserTokens(
        @Param("userId") Long userId,
        @Param("now") Instant now
    );

    @Query("""
        SELECT COUNT(rt)
        FROM RefreshToken rt
        WHERE rt.user.id = :userId
          AND rt.usedAt IS NULL
          AND rt.revokedAt IS NULL
          AND rt.createdAt <= :now
          AND rt.expiresAt > :now
        """)
    long countActiveUserTokens(
        @Param("userId") Long userId,
        @Param("now") Instant now
    );

    // ==========================================
    // TOKEN CLEANUP CANDIDATES
    // ==========================================

    @Query("""
        SELECT DISTINCT rt.familyId
        FROM RefreshToken rt
        WHERE rt.expiresAt <= :cutoff
          AND NOT EXISTS (
              SELECT other.id
              FROM RefreshToken other
              WHERE other.familyId = rt.familyId
                AND other.expiresAt > :cutoff
          )
        """)
    List<UUID> findExpiredFamilyIds(
        @Param("cutoff") Instant cutoff
    );
    @Query("""
        SELECT DISTINCT rt.familyId FROM RefreshToken rt
        WHERE rt.expiresAt <= :cutoff AND NOT EXISTS (
            SELECT other.id FROM RefreshToken other
            WHERE other.familyId = rt.familyId AND other.expiresAt > :cutoff)
        ORDER BY rt.familyId
        """)
    List<UUID> findCleanupCandidates(@Param("cutoff") Instant cutoff, Pageable pageable);

    @Query("SELECT DISTINCT rt.user.id FROM RefreshToken rt WHERE rt.familyId = :family")
    List<Long> findFamilyOwnerIds(@Param("family") UUID family);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
        DELETE FROM public.refresh_tokens rt
        WHERE rt.family_id = :family AND rt.user_id = :owner
          AND NOT EXISTS (SELECT 1 FROM public.refresh_tokens other
              WHERE other.family_id = :family
                AND (other.expires_at > :cutoff OR other.user_id <> :owner))
        """, nativeQuery = true)
    int deleteExpiredFamily(@Param("family") UUID family, @Param("owner") Long owner,
                            @Param("cutoff") Instant cutoff);
}
