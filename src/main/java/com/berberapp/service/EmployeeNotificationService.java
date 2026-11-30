package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationReferenceType;
import com.berberapp.enums.NotificationType;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class EmployeeNotificationService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final NotificationService notificationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeNotificationService(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    // ==========================================
    // RESOLVE RECIPIENT
    // ==========================================

    private User resolveRecipient(Employee employee) {

        if (employee == null || !employee.isActive()) {
            return null;
        }

        User user = employee.getUser();

        if (user == null) {
            return null;
        }

        if (user.getId() == null || user.getId() <= 0) {
            return null;
        }

        if (!user.isActive()) {
            return null;
        }

        if (!"EMPLOYEE".equals(user.getRole())) {
            return null;
        }

        return user;
    }

    // ==========================================
    // CREATE EMPLOYEE NOTIFICATION
    // ==========================================

    private boolean createEmployeeNotification(

            Employee employee,
            NotificationType type,
            String title,
            String message,
            NotificationReferenceType referenceType,
            Long referenceId) {

        User recipient = resolveRecipient(employee);

        if (recipient == null) {
            return false;
        }

        return notificationService.createNotification(
                recipient.getId(),
                type,
                title,
                message,
                referenceType,
                referenceId);
    }

    // ==========================================
    // FORMAT DATE TIME
    // ==========================================

    private String formatDateTime(LocalDateTime dateTime) {

        return dateTime.format(DATE_FORMATTER);
    }

    // ==========================================
    // WORKING HOURS UPDATED
    // ==========================================

    public boolean notifyWorkingHoursUpdated(
            EmployeeWorkingHours workingHours) {

        Employee employee = workingHours.getEmployee();

        String message;

        if (workingHours.isWorkingDay()) {

            message =
                    getTurkishDayName(
                            workingHours.getDayOfWeek().name())
                    + " gunu mesai saatleriniz "
                    + workingHours.getStartTime()
                    + " - "
                    + workingHours.getEndTime()
                    + " olarak guncellendi.";

        } else {

            message =
                    getTurkishDayName(
                            workingHours.getDayOfWeek().name())
                    + " gunu tatil olarak belirlendi.";
        }

        return createEmployeeNotification(

                employee,

                NotificationType
                    .EMPLOYEE_WORKING_HOURS_UPDATED,

                "Mesai saatleriniz guncellendi",

                message,

                NotificationReferenceType
                    .EMPLOYEE_WORKING_HOURS,

                workingHours.getId());
    }

    // ==========================================
    // WEEKLY SCHEDULE UPDATED
    // ==========================================

    public boolean notifyWeeklyScheduleUpdated(
            Employee employee) {

        return createEmployeeNotification(

                employee,

                NotificationType
                    .EMPLOYEE_WORKING_HOURS_UPDATED,

                "Haftalik mesai programiniz guncellendi",

                "Haftalik calisma programiniz "
                    + "isletme sahibi tarafindan guncellendi. "
                    + "Yeni programinizi kontrol edebilirsiniz.",

                NotificationReferenceType.EMPLOYEE,

                employee.getId());
    }

    // ==========================================
    // LEAVE CREATED
    // ==========================================

    public boolean notifyLeaveCreated(
            EmployeeLeave leave) {

        String message =
                formatDateTime(leave.getStartDateTime())
                + " - "
                + formatDateTime(leave.getEndDateTime())
                + " tarihleri arasinda "
                + getTurkishLeaveType(
                        leave.getLeaveType().name())
                + " tanimlandi.";

        return createEmployeeNotification(

                leave.getEmployee(),

                NotificationType.EMPLOYEE_LEAVE_CREATED,

                "Yeni izin tanimlandi",

                message,

                NotificationReferenceType.EMPLOYEE_LEAVE,

                leave.getId());
    }

    // ==========================================
    // LEAVE UPDATED
    // ==========================================

    public boolean notifyLeaveUpdated(
            EmployeeLeave leave) {

        String message =
                "Izin bilgileriniz guncellendi. "
                + "Yeni izin araligi: "
                + formatDateTime(leave.getStartDateTime())
                + " - "
                + formatDateTime(leave.getEndDateTime())
                + ". Izin tipi: "
                + getTurkishLeaveType(
                        leave.getLeaveType().name())
                + ".";

        return createEmployeeNotification(

                leave.getEmployee(),

                NotificationType.EMPLOYEE_LEAVE_UPDATED,

                "Izin bilgileriniz guncellendi",

                message,

                NotificationReferenceType.EMPLOYEE_LEAVE,

                leave.getId());
    }

    // ==========================================
    // LEAVE DELETED
    // ==========================================

    public boolean notifyLeaveDeleted(
            EmployeeLeave leave) {

        String message =
                formatDateTime(leave.getStartDateTime())
                + " - "
                + formatDateTime(leave.getEndDateTime())
                + " tarihleri arasindaki izniniz kaldirildi.";

        return createEmployeeNotification(

                leave.getEmployee(),

                NotificationType.EMPLOYEE_LEAVE_DELETED,

                "Izniniz kaldirildi",

                message,

                NotificationReferenceType.EMPLOYEE_LEAVE,

                leave.getId());
    }

    // ==========================================
    // SERVICE ASSIGNED
    // ==========================================

    public boolean notifyServiceAssigned(

            Employee employee,
            BarberService service) {

        String message =
                service.getName()
                + " hizmeti size atandi.";

        return createEmployeeNotification(

                employee,

                NotificationType.EMPLOYEE_SERVICE_ASSIGNED,

                "Yeni hizmet atandi",

                message,

                NotificationReferenceType.BARBER_SERVICE,

                service.getId());
    }

    // ==========================================
    // SERVICE REMOVED
    // ==========================================

    public boolean notifyServiceRemoved(

            Employee employee,
            BarberService service) {

        String message =
                service.getName()
                + " hizmeti hizmet listenizden kaldirildi.";

        return createEmployeeNotification(

                employee,

                NotificationType.EMPLOYEE_SERVICE_REMOVED,

                "Hizmet atamasi kaldirildi",

                message,

                NotificationReferenceType.BARBER_SERVICE,

                service.getId());
    }

    // ==========================================
    // PROFILE UPDATED
    // ==========================================

    public boolean notifyProfileUpdated(
            Employee employee) {

        return createEmployeeNotification(

                employee,

                NotificationType.EMPLOYEE_PROFILE_UPDATED,

                "Profil bilgileriniz guncellendi",

                "Profil bilgileriniz isletme sahibi "
                    + "tarafindan guncellendi. "
                    + "Yeni bilgilerinizi kontrol edebilirsiniz.",

                NotificationReferenceType.EMPLOYEE,

                employee.getId());
    }

    // ==========================================
    // TURKISH DAY NAME
    // ==========================================

    private String getTurkishDayName(String day) {

        return switch (day) {

            case "MONDAY" -> "Pazartesi";

            case "TUESDAY" -> "Sali";

            case "WEDNESDAY" -> "Carsamba";

            case "THURSDAY" -> "Persembe";

            case "FRIDAY" -> "Cuma";

            case "SATURDAY" -> "Cumartesi";

            case "SUNDAY" -> "Pazar";

            default -> day;
        };
    }

    // ==========================================
    // TURKISH LEAVE TYPE
    // ==========================================

    private String getTurkishLeaveType(String leaveType) {

        return switch (leaveType) {

            case "ANNUAL_LEAVE" -> "Yillik izin";

            case "SICK_LEAVE" -> "Hastalik izni";

            case "PERSONAL_LEAVE" -> "Kisisel izin";

            case "HOURLY_LEAVE" -> "Saatlik izin";

            default -> leaveType;
        };
    }
}