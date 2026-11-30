package com.berberapp.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.berberapp.entity.EmployeeLeave;

public interface EmployeeLeaveRepository
        extends JpaRepository<EmployeeLeave, Long> {

    // ==========================================
    // EXISTING QUERIES
    // ==========================================

    List<EmployeeLeave> findByEmployeeId(
            Long employeeId);

    List<EmployeeLeave> findByEmployeeIdOrderByStartDateTimeAsc(
            Long employeeId);

    Optional<EmployeeLeave> findByIdAndEmployeeBarberShopOwnerId(
            Long id,
            Long ownerId);

    // ==========================================
    // OVERLAPPING LEAVES
    // ==========================================

    @Query("""
        SELECT l FROM EmployeeLeave l
        WHERE l.employee.id = :employeeId
        AND l.startDateTime < :endDateTime
        AND l.endDateTime > :startDateTime
        """)
    List<EmployeeLeave> findOverlappingLeaves(
            @Param("employeeId") Long employeeId,
            @Param("startDateTime") LocalDateTime startDateTime,
            @Param("endDateTime") LocalDateTime endDateTime);

    // ==========================================
    // EMPLOYEE OWN LEAVE DETAIL
    // ==========================================

    Optional<EmployeeLeave> findByIdAndEmployeeId(
            Long id,
            Long employeeId);

    // ==========================================
    // EMPLOYEE UPCOMING LEAVES
    // ==========================================

    @Query("""
        SELECT l FROM EmployeeLeave l
        WHERE l.employee.id = :employeeId
        AND l.startDateTime > :now
        ORDER BY l.startDateTime ASC, l.id ASC
        """)
    List<EmployeeLeave> findUpcomingLeaves(
            @Param("employeeId") Long employeeId,
            @Param("now") LocalDateTime now);

    // ==========================================
    // EMPLOYEE CURRENT LEAVES
    // ==========================================

    @Query("""
        SELECT l FROM EmployeeLeave l
        WHERE l.employee.id = :employeeId
        AND l.startDateTime <= :now
        AND l.endDateTime > :now
        ORDER BY l.startDateTime ASC, l.id ASC
        """)
    List<EmployeeLeave> findCurrentLeaves(
            @Param("employeeId") Long employeeId,
            @Param("now") LocalDateTime now);
    
    Optional<EmployeeLeave>
    findFirstByEmployeeIdAndStartDateTimeAfterOrderByStartDateTimeAscIdAsc(
            Long employeeId,
            LocalDateTime now);
}