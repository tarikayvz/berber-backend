package com.berberapp.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.berberapp.entity.User;

import jakarta.persistence.LockModeType;

public interface UserRepository
        extends JpaRepository<User, Long> {

    // ==========================================
    // BASIC USER QUERIES
    // ==========================================

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRole(String role);

    // ==========================================
    // ACTIVE USER QUERIES
    // ==========================================

    Optional<User> findByEmailAndActiveTrue(
            String email);

    List<User> findByRoleAndActiveTrue(
            String role);

    // ==========================================
    // ROLE BASED USER QUERIES
    // ==========================================

    Optional<User> findByIdAndRole(
            Long id,
            String role);

    Optional<User> findByEmailAndRole(
            String email,
            String role);

    // ==========================================
    // PESSIMISTIC LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT u FROM User u
        WHERE u.email = :email
        """)
    Optional<User> findByEmailForUpdate(
            @Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT u FROM User u
        WHERE u.id = :userId
        """)
    Optional<User> findByIdForUpdate(
            @Param("userId") Long userId);
}