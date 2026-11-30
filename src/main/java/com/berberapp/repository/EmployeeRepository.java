package com.berberapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.berberapp.entity.Employee;

import jakarta.persistence.LockModeType;

public interface EmployeeRepository
        extends JpaRepository<Employee, Long> {

    // ==========================================
    // BASIC EMPLOYEE QUERIES
    // ==========================================

    List<Employee> findByBarberShopId(Long shopId);

    List<Employee> findByBarberShopIdAndActiveTrue(
            Long shopId);

    Optional<Employee> findByIdAndBarberShopId(
            Long id,
            Long shopId);

    Optional<Employee> findByIdAndBarberShopOwnerId(
            Long id,
            Long ownerId);

    // ==========================================
    // EMPLOYEE ACCOUNT QUERIES
    // ==========================================

    Optional<Employee> findByUserId(Long userId);

    Optional<Employee> findByUserEmail(String email);

    boolean existsByUserId(Long userId);

    Optional<Employee>
            findByUserIdAndActiveTrueAndUserActiveTrue(
                    Long userId);

    Optional<Employee>
            findByUserEmailAndActiveTrueAndUserActiveTrue(
                    String email);

    List<Employee> findByBarberShopIdAndUserIsNull(
            Long shopId);

    List<Employee> findByBarberShopIdAndUserIsNotNull(
            Long shopId);

    // ==========================================
    // PESSIMISTIC LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e FROM Employee e
        WHERE e.id = :employeeId
        AND e.barberShop.owner.id = :ownerId
        """)
    Optional<Employee> findOwnedEmployeeForUpdate(
            @Param("employeeId") Long employeeId,
            @Param("ownerId") Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e FROM Employee e
        WHERE e.id = :employeeId
        """)
    Optional<Employee> findByIdForUpdate(
            @Param("employeeId") Long employeeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e FROM Employee e
        WHERE e.user.id = :userId
        """)
    Optional<Employee> findByUserIdForUpdate(
            @Param("userId") Long userId);
}