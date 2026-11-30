package com.berberapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.berberapp.entity.EmployeeServiceAssignment;

public interface EmployeeServiceAssignmentRepository
        extends JpaRepository<EmployeeServiceAssignment, Long> {

    // ==========================================
    // EXISTING QUERIES
    // ==========================================

    List<EmployeeServiceAssignment> findByEmployeeId(
            Long employeeId);

    List<EmployeeServiceAssignment> findByServiceId(
            Long serviceId);

    boolean existsByEmployeeIdAndServiceId(
            Long employeeId,
            Long serviceId);

    Optional<EmployeeServiceAssignment>
        findByEmployeeIdAndServiceId(
            Long employeeId,
            Long serviceId);

    List<EmployeeServiceAssignment>
        findByServiceIdAndEmployeeActiveTrueAndServiceActiveTrue(
            Long serviceId);

    // ==========================================
    // EMPLOYEE OWN SERVICES
    // ==========================================

    @Query("""
        SELECT a FROM EmployeeServiceAssignment a
        JOIN FETCH a.service s
        WHERE a.employee.id = :employeeId
        ORDER BY s.name ASC, s.id ASC
        """)
    List<EmployeeServiceAssignment> findOwnServices(
            @Param("employeeId") Long employeeId);

    // ==========================================
    // EMPLOYEE OWN SERVICE DETAIL
    // ==========================================

    @Query("""
        SELECT a FROM EmployeeServiceAssignment a
        JOIN FETCH a.service s
        WHERE a.employee.id = :employeeId
        AND s.id = :serviceId
        """)
    Optional<EmployeeServiceAssignment> findOwnServiceById(
            @Param("employeeId") Long employeeId,
            @Param("serviceId") Long serviceId);
    
    long countByEmployeeId(Long employeeId);

    long countByEmployeeIdAndServiceActiveTrue(
            Long employeeId);

    long countByEmployeeIdAndServiceActiveFalse(
            Long employeeId);
}