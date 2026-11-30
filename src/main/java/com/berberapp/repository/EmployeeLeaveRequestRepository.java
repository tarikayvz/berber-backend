package com.berberapp.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.enums.LeaveRequestStatus;

import jakarta.persistence.LockModeType;

@Repository
public interface EmployeeLeaveRequestRepository
        extends JpaRepository<EmployeeLeaveRequest, Long> {

    // ==========================================
    // EMPLOYEE QUERIES
    // ==========================================

    List<EmployeeLeaveRequest>
        findByEmployeeIdOrderByCreatedAtDescIdDesc(
                Long employeeId);

    List<EmployeeLeaveRequest>
        findByEmployeeIdAndStatusOrderByCreatedAtDescIdDesc(
                Long employeeId,
                LeaveRequestStatus status);

    Optional<EmployeeLeaveRequest>
        findByIdAndEmployeeId(
                Long id,
                Long employeeId);

    long countByEmployeeIdAndStatus(
            Long employeeId,
            LeaveRequestStatus status);

    // ==========================================
    // OWNER QUERIES
    // ==========================================

    List<EmployeeLeaveRequest>
        findByEmployeeBarberShopOwnerIdOrderByCreatedAtDescIdDesc(
                Long ownerId);

    List<EmployeeLeaveRequest>
        findByEmployeeBarberShopOwnerIdAndStatusOrderByCreatedAtDescIdDesc(
                Long ownerId,
                LeaveRequestStatus status);

    Optional<EmployeeLeaveRequest>
        findByIdAndEmployeeBarberShopOwnerId(
                Long id,
                Long ownerId);

    long countByEmployeeBarberShopOwnerIdAndStatus(
            Long ownerId,
            LeaveRequestStatus status);

    // ==========================================
    // OWNER SHOP FILTER
    // ==========================================

    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        JOIN FETCH r.employee e
        JOIN FETCH e.barberShop s
        WHERE s.owner.id = :ownerId
          AND (:shopId IS NULL OR s.id = :shopId)
          AND (:employeeId IS NULL OR e.id = :employeeId)
          AND (:status IS NULL OR r.status = :status)
        ORDER BY r.createdAt DESC, r.id DESC
        """)
    List<EmployeeLeaveRequest> findFilteredOwnerRequests(

            @Param("ownerId")
            Long ownerId,

            @Param("shopId")
            Long shopId,

            @Param("employeeId")
            Long employeeId,

            @Param("status")
            LeaveRequestStatus status);

    // ==========================================
    // EMPLOYEE STATUS FILTER
    // ==========================================

    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        WHERE r.employee.id = :employeeId
          AND (:status IS NULL OR r.status = :status)
        ORDER BY r.createdAt DESC, r.id DESC
        """)
    List<EmployeeLeaveRequest> findFilteredEmployeeRequests(

            @Param("employeeId")
            Long employeeId,

            @Param("status")
            LeaveRequestStatus status);

    // ==========================================
    // OVERLAPPING LEAVE REQUESTS
    // ==========================================

    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        WHERE r.employee.id = :employeeId
          AND r.status = :status
          AND r.startDateTime < :endDateTime
          AND r.endDateTime > :startDateTime
        ORDER BY r.startDateTime ASC, r.id ASC
        """)
    List<EmployeeLeaveRequest> findOverlappingRequests(

            @Param("employeeId")
            Long employeeId,

            @Param("startDateTime")
            LocalDateTime startDateTime,

            @Param("endDateTime")
            LocalDateTime endDateTime,

            @Param("status")
            LeaveRequestStatus status);

    // ==========================================
    // OVERLAP CHECK FOR UPDATE
    // ==========================================

    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        WHERE r.employee.id = :employeeId
          AND r.id <> :excludedRequestId
          AND r.status = :status
          AND r.startDateTime < :endDateTime
          AND r.endDateTime > :startDateTime
        ORDER BY r.startDateTime ASC, r.id ASC
        """)
    List<EmployeeLeaveRequest>
        findOverlappingRequestsExcludingId(

            @Param("employeeId")
            Long employeeId,

            @Param("excludedRequestId")
            Long excludedRequestId,

            @Param("startDateTime")
            LocalDateTime startDateTime,

            @Param("endDateTime")
            LocalDateTime endDateTime,

            @Param("status")
            LeaveRequestStatus status);

    // ==========================================
    // PESSIMISTIC WRITE LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        WHERE r.id = :requestId
        """)
    Optional<EmployeeLeaveRequest> findByIdForUpdate(

            @Param("requestId")
            Long requestId);

    // ==========================================
    // EMPLOYEE OWN REQUEST LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        WHERE r.id = :requestId
          AND r.employee.id = :employeeId
        """)
    Optional<EmployeeLeaveRequest>
        findByIdAndEmployeeIdForUpdate(

            @Param("requestId")
            Long requestId,

            @Param("employeeId")
            Long employeeId);

    // ==========================================
    // OWNER REQUEST LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        WHERE r.id = :requestId
          AND r.employee.barberShop.owner.id = :ownerId
        """)
    Optional<EmployeeLeaveRequest>
        findOwnedRequestForUpdate(

            @Param("requestId")
            Long requestId,

            @Param("ownerId")
            Long ownerId);

    // ==========================================
    // APPROVED LEAVE RELATION
    // ==========================================

    Optional<EmployeeLeaveRequest>
        findByApprovedLeaveId(Long approvedLeaveId);

    boolean existsByApprovedLeaveId(
            Long approvedLeaveId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM EmployeeLeaveRequest r
        WHERE r.approvedLeave.id = :leaveId
        """)
    Optional<EmployeeLeaveRequest>
        findByApprovedLeaveIdForUpdate(

            @Param("leaveId")
            Long leaveId);

    // ==========================================
    // EMPLOYEE DASHBOARD STATISTICS
    // ==========================================

    @Query("""
        SELECT r.status, COUNT(r)
        FROM EmployeeLeaveRequest r
        WHERE r.employee.id = :employeeId
        GROUP BY r.status
        """)
    List<Object[]> countRequestsByEmployeeGroupedByStatus(

            @Param("employeeId")
            Long employeeId);

    // ==========================================
    // OWNER DASHBOARD STATISTICS
    // ==========================================

    @Query("""
        SELECT r.status, COUNT(r)
        FROM EmployeeLeaveRequest r
        WHERE r.employee.barberShop.owner.id = :ownerId
          AND (:shopId IS NULL
               OR r.employee.barberShop.id = :shopId)
        GROUP BY r.status
        """)
    List<Object[]> countRequestsByOwnerGroupedByStatus(

            @Param("ownerId")
            Long ownerId,

            @Param("shopId")
            Long shopId);
}