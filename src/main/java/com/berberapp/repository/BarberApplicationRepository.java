
package com.berberapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.berberapp.entity.BarberApplication;
import com.berberapp.enums.ApplicationStatus;

import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface BarberApplicationRepository
        extends JpaRepository<BarberApplication, Long> {

    List<BarberApplication> findByUserId(Long userId);

    List<BarberApplication> findByStatus(
            ApplicationStatus status);

    boolean existsByUserIdAndStatus(
            Long userId,
            ApplicationStatus status);
    

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT a FROM BarberApplication a WHERE a.id = :id")
Optional<BarberApplication> findByIdForUpdate(
        @Param("id") Long id);

}
