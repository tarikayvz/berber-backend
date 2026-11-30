package com.berberapp.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.berberapp.entity.Appointment;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationReferenceType;
import com.berberapp.enums.NotificationType;

import com.berberapp.projection.EmployeeAppointmentStatisticsProjection;
import com.berberapp.projection.EmployeeDailyStatisticsProjection;

import jakarta.persistence.LockModeType;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    // ==========================================
    // CUSTOMER APPOINTMENTS
    // ==========================================

    List<Appointment>
        findByCustomerIdOrderByStartDateTimeDesc(
            Long customerId);

    Optional<Appointment> findByIdAndCustomerId(
            Long id,
            Long customerId);

    // ==========================================
    // BARBER SHOP APPOINTMENTS
    // ==========================================

    List<Appointment>
        findByBarberShopIdOrderByStartDateTimeAsc(
            Long shopId);

    Optional<Appointment> findByIdAndBarberShopOwnerId(
            Long id,
            Long ownerId);

    List<Appointment>
        findByBarberShopIdAndStatusOrderByStartDateTimeAsc(
            Long shopId,
            AppointmentStatus status);

    // ==========================================
    // EMPLOYEE APPOINTMENTS
    // ==========================================

    List<Appointment>
        findByEmployeeIdOrderByStartDateTimeAsc(
            Long employeeId);

    // YENI: Calisanin kendi randevu detayini bul

    @Query("""
        SELECT a FROM Appointment a
        JOIN FETCH a.customer
        JOIN FETCH a.employee
        JOIN FETCH a.barberShop
        JOIN FETCH a.service
        WHERE a.id = :id
        AND a.employee.id = :employeeId
        """)
    Optional<Appointment> findByIdAndEmployeeId(
            @Param("id") Long id,
            @Param("employeeId") Long employeeId);

    // YENI: Calisanin filtrelenmis randevulari

    @Query("""
        SELECT a FROM Appointment a
        JOIN FETCH a.customer
        JOIN FETCH a.employee
        JOIN FETCH a.barberShop
        JOIN FETCH a.service
        WHERE a.employee.id = :employeeId
        AND a.startDateTime >= :startDateTime
        AND a.startDateTime < :endDateTime
        AND (
            :status IS NULL
            OR a.status = :status
        )
        ORDER BY a.startDateTime ASC, a.id ASC
        """)
    List<Appointment> findFilteredEmployeeAppointments(

            @Param("employeeId")
            Long employeeId,

            @Param("startDateTime")
            LocalDateTime startDateTime,

            @Param("endDateTime")
            LocalDateTime endDateTime,

            @Param("status")
            AppointmentStatus status
    );

    // YENI: Calisanin yaklasan randevulari

    @Query("""
        SELECT a FROM Appointment a
        JOIN FETCH a.customer
        JOIN FETCH a.employee
        JOIN FETCH a.barberShop
        JOIN FETCH a.service
        WHERE a.employee.id = :employeeId
        AND a.startDateTime > :now
        AND a.status IN :statuses
        ORDER BY a.startDateTime ASC, a.id ASC
        """)
    List<Appointment> findUpcomingEmployeeAppointments(

            @Param("employeeId")
            Long employeeId,

            @Param("now")
            LocalDateTime now,

            @Param("statuses")
            List<AppointmentStatus> statuses,

            Pageable pageable
    );

    // ==========================================
    // OVERLAPPING EMPLOYEE APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.employee.id = :employeeId
        AND a.status IN :statuses
        AND a.startDateTime < :endDateTime
        AND a.endDateTime > :startDateTime
        """)
    List<Appointment> findOverlappingAppointments(

            @Param("employeeId")
            Long employeeId,

            @Param("startDateTime")
            LocalDateTime startDateTime,

            @Param("endDateTime")
            LocalDateTime endDateTime,

            @Param("statuses")
            List<AppointmentStatus> statuses
    );

    // ==========================================
    // OVERLAPPING CUSTOMER APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.customer.id = :customerId
        AND a.status IN :statuses
        AND a.startDateTime < :endDateTime
        AND a.endDateTime > :startDateTime
        """)
    List<Appointment> findOverlappingCustomerAppointments(

            @Param("customerId")
            Long customerId,

            @Param("startDateTime")
            LocalDateTime startDateTime,

            @Param("endDateTime")
            LocalDateTime endDateTime,

            @Param("statuses")
            List<AppointmentStatus> statuses
    );

    // ==========================================
    // PESSIMISTIC LOCK
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a FROM Appointment a
        WHERE a.id = :appointmentId
        """)
    Optional<Appointment> findByIdForUpdate(

            @Param("appointmentId")
            Long appointmentId
    );

    // ==========================================
    // OWNER FILTERED APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.barberShop.id = :shopId
        AND a.startDateTime >= :startDateTime
        AND a.startDateTime < :endDateTime
        AND (
            :employeeId IS NULL
            OR a.employee.id = :employeeId
        )
        AND (
            :status IS NULL
            OR a.status = :status
        )
        ORDER BY a.startDateTime ASC, a.id ASC
        """)
    List<Appointment> findFilteredAppointments(

            @Param("shopId")
            Long shopId,

            @Param("startDateTime")
            LocalDateTime startDateTime,

            @Param("endDateTime")
            LocalDateTime endDateTime,

            @Param("employeeId")
            Long employeeId,

            @Param("status")
            AppointmentStatus status
    );

    // ==========================================
    // ACTIVE FUTURE EMPLOYEE APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.employee.id = :employeeId
        AND a.status IN :statuses
        AND (
            a.endDateTime > :now
            OR a.status = :inProgressStatus
        )
        ORDER BY a.startDateTime ASC
        """)
    List<Appointment> findActiveFutureAppointments(

            @Param("employeeId")
            Long employeeId,

            @Param("now")
            LocalDateTime now,

            @Param("statuses")
            List<AppointmentStatus> statuses,

            @Param("inProgressStatus")
            AppointmentStatus inProgressStatus
    );

    // ==========================================
    // ACTIVE FUTURE SERVICE APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.service.id = :serviceId
        AND a.status IN :statuses
        AND (
            a.endDateTime > :now
            OR a.status = :inProgressStatus
        )
        ORDER BY a.startDateTime ASC
        """)
    List<Appointment> findActiveFutureAppointmentsByService(

            @Param("serviceId")
            Long serviceId,

            @Param("now")
            LocalDateTime now,

            @Param("statuses")
            List<AppointmentStatus> statuses,

            @Param("inProgressStatus")
            AppointmentStatus inProgressStatus
    );

    // ==========================================
    // ACTIVE EMPLOYEE AND SERVICE APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a FROM Appointment a
        WHERE a.employee.id = :employeeId
        AND a.service.id = :serviceId
        AND a.status IN :statuses
        AND (
            a.endDateTime > :now
            OR a.status = :inProgressStatus
        )
        ORDER BY a.startDateTime ASC
        """)
    List<Appointment>
        findActiveFutureAppointmentsByEmployeeAndService(

            @Param("employeeId")
            Long employeeId,

            @Param("serviceId")
            Long serviceId,

            @Param("now")
            LocalDateTime now,

            @Param("statuses")
            List<AppointmentStatus> statuses,

            @Param("inProgressStatus")
            AppointmentStatus inProgressStatus
    );

    // ==========================================
    // EXPIRED PENDING APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a.id
        FROM Appointment a
        WHERE a.status = :status
        AND a.startDateTime <= :now
        ORDER BY a.startDateTime ASC, a.id ASC
        """)
    List<Long> findExpiredPendingAppointmentIds(

            @Param("status")
            AppointmentStatus status,

            @Param("now")
            LocalDateTime now,

            Pageable pageable
    );

    // ==========================================
    // EXPIRED CONFIRMED APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a.id
        FROM Appointment a
        WHERE a.status = :status
        AND a.endDateTime <= :now
        ORDER BY a.endDateTime ASC, a.id ASC
        """)
    List<Long> findExpiredConfirmedAppointmentIds(

            @Param("status")
            AppointmentStatus status,

            @Param("now")
            LocalDateTime now,

            Pageable pageable
    );

    // ==========================================
    // OVERDUE IN PROGRESS APPOINTMENTS
    // ==========================================

    @Query("""
        SELECT a.id
        FROM Appointment a
        WHERE a.status = :status
        AND a.endDateTime <= :now
        ORDER BY a.endDateTime ASC, a.id ASC
        """)
    List<Long> findOverdueInProgressAppointmentIds(

            @Param("status")
            AppointmentStatus status,

            @Param("now")
            LocalDateTime now,

            Pageable pageable
    );

    @Query("""
        SELECT COUNT(a)
        FROM Appointment a
        WHERE a.status = :status
        AND a.endDateTime <= :now
        """)
    long countOverdueAppointments(

            @Param("status")
            AppointmentStatus status,

            @Param("now")
            LocalDateTime now
    );

 

 // ==========================================
 // APPOINTMENTS REQUIRING REMINDER
 // ==========================================

 @Query("""
     SELECT a.id
     FROM Appointment a

     JOIN a.employee e
     LEFT JOIN e.user eu

     WHERE a.status = :status

     AND a.startDateTime > :now

     AND a.startDateTime <= :reminderUntil

     AND (

         NOT EXISTS (

             SELECT n.id
             FROM Notification n

             WHERE n.referenceId = a.id

             AND n.referenceType = :referenceType

             AND n.type = :notificationType

             AND n.recipient.id = a.customer.id

         )

         OR (

             e.active = true

             AND eu.id IS NOT NULL

             AND eu.active = true

             AND eu.role = 'EMPLOYEE'

             AND NOT EXISTS (

                 SELECT en.id
                 FROM Notification en

                 WHERE en.referenceId = a.id

                 AND en.referenceType = :referenceType

                 AND en.type = :notificationType

                 AND en.recipient.id = eu.id

             )
         )
     )

     ORDER BY a.startDateTime ASC, a.id ASC
     """)

 List<Long> findAppointmentsRequiringReminder(

         @Param("status")
         AppointmentStatus status,

         @Param("now")
         LocalDateTime now,

         @Param("reminderUntil")
         LocalDateTime reminderUntil,

         @Param("referenceType")
         NotificationReferenceType referenceType,

         @Param("notificationType")
         NotificationType notificationType,

         Pageable pageable
 );
    
 // ==========================================
 // EMPLOYEE APPOINTMENT LOCK
 // ==========================================

 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("""
     SELECT a
     FROM Appointment a
     WHERE a.id = :appointmentId
     AND a.employee.id = :employeeId
     """)
 Optional<Appointment> findByIdAndEmployeeIdForUpdate(

     @Param("appointmentId") Long appointmentId,

     @Param("employeeId") Long employeeId
 );
 
//==========================================
//EMPLOYEE DASHBOARD - PERIOD STATISTICS
//==========================================

@Query(value = """
  SELECT
      COUNT(*) AS "totalAppointments",

      COUNT(*) FILTER (
          WHERE a.status = 'PENDING'
      ) AS "pendingAppointments",

      COUNT(*) FILTER (
          WHERE a.status = 'CONFIRMED'
      ) AS "confirmedAppointments",

      COUNT(*) FILTER (
          WHERE a.status = 'IN_PROGRESS'
      ) AS "inProgressAppointments",

      COUNT(*) FILTER (
          WHERE a.status = 'COMPLETED'
      ) AS "completedAppointments",

      COUNT(*) FILTER (
          WHERE a.status = 'CANCELLED'
      ) AS "cancelledAppointments",

      COUNT(*) FILTER (
          WHERE a.status = 'REJECTED'
      ) AS "rejectedAppointments",

      COUNT(*) FILTER (
          WHERE a.status = 'NO_SHOW'
      ) AS "noShowAppointments",

      COALESCE(
          SUM(a.total_price) FILTER (
              WHERE a.status IN (
                  'PENDING',
                  'CONFIRMED',
                  'IN_PROGRESS',
                  'COMPLETED'
              )
          ), 0
      ) AS "expectedRevenue",

      COALESCE(
          SUM(a.total_price) FILTER (
              WHERE a.status = 'COMPLETED'
          ), 0
      ) AS "completedRevenue"

  FROM appointments a

  WHERE a.employee_id = :employeeId

    AND a.start_date_time >= :startDateTime

    AND a.start_date_time < :endDateTime

  """, nativeQuery = true)
EmployeeAppointmentStatisticsProjection
      findEmployeeAppointmentStatistics(

      @Param("employeeId")
      Long employeeId,

      @Param("startDateTime")
      LocalDateTime startDateTime,

      @Param("endDateTime")
      LocalDateTime endDateTime);

@Query(value = """
SELECT
    CAST(a.start_date_time AS DATE) AS "date",

    COUNT(*) AS "totalAppointments",

    COUNT(*) FILTER (
        WHERE a.status = 'PENDING'
    ) AS "pendingAppointments",

    COUNT(*) FILTER (
        WHERE a.status = 'CONFIRMED'
    ) AS "confirmedAppointments",

    COUNT(*) FILTER (
        WHERE a.status = 'IN_PROGRESS'
    ) AS "inProgressAppointments",

    COUNT(*) FILTER (
        WHERE a.status = 'COMPLETED'
    ) AS "completedAppointments",

    COUNT(*) FILTER (
        WHERE a.status = 'CANCELLED'
    ) AS "cancelledAppointments",

    COUNT(*) FILTER (
        WHERE a.status = 'REJECTED'
    ) AS "rejectedAppointments",

    COUNT(*) FILTER (
        WHERE a.status = 'NO_SHOW'
    ) AS "noShowAppointments",

    COALESCE(
        SUM(a.total_price) FILTER (
            WHERE a.status IN (
                'PENDING',
                'CONFIRMED',
                'IN_PROGRESS',
                'COMPLETED'
            )
        ), 0
    ) AS "expectedRevenue",

    COALESCE(
        SUM(a.total_price) FILTER (
            WHERE a.status = 'COMPLETED'
        ), 0
    ) AS "completedRevenue"

FROM appointments a

WHERE a.employee_id = :employeeId

  AND a.start_date_time >= :startDateTime

  AND a.start_date_time < :endDateTime

GROUP BY CAST(a.start_date_time AS DATE)

ORDER BY CAST(a.start_date_time AS DATE) ASC

""", nativeQuery = true)
List<EmployeeDailyStatisticsProjection>
    findEmployeeDailyStatistics(

            @Param("employeeId")
            Long employeeId,

            @Param("startDateTime")
            LocalDateTime startDateTime,

            @Param("endDateTime")
            LocalDateTime endDateTime);
}