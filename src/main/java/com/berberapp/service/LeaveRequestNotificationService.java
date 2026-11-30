package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationReferenceType;
import com.berberapp.enums.NotificationType;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class LeaveRequestNotificationService {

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

    public LeaveRequestNotificationService(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    // ==========================================
    // VALIDATE REQUEST
    // ==========================================

    private boolean isValidRequest(
            EmployeeLeaveRequest request) {

        return request != null

                && request.getId() != null

                && request.getId() > 0

                && request.getEmployee() != null;
    }

    // ==========================================
    // VALIDATE RECIPIENT
    // ==========================================

    private boolean isValidRecipient(

            User user,

            String requiredRole) {

        return user != null

                && user.getId() != null

                && user.getId() > 0

                && user.isActive()

                && requiredRole.equals(user.getRole());
    }

    // ==========================================
    // RESOLVE OWNER RECIPIENT
    // ==========================================

    private User resolveOwnerRecipient(
            EmployeeLeaveRequest request) {

        if (!isValidRequest(request)) {

            return null;
        }

        Employee employee = request.getEmployee();

        BarberShop shop = employee.getBarberShop();

        if (shop == null) {

            return null;
        }

        User owner = shop.getOwner();

        if (!isValidRecipient(owner, "BARBER_OWNER")) {

            return null;
        }

        return owner;
    }

    // ==========================================
    // RESOLVE EMPLOYEE RECIPIENT
    // ==========================================

    private User resolveEmployeeRecipient(
            EmployeeLeaveRequest request) {

        if (!isValidRequest(request)) {

            return null;
        }

        Employee employee = request.getEmployee();

        if (!employee.isActive()) {

            return null;
        }

        User user = employee.getUser();

        if (!isValidRecipient(user, "EMPLOYEE")) {

            return null;
        }

        return user;
    }

    // ==========================================
    // FORMAT DATE
    // ==========================================

    private String formatDate(LocalDateTime dateTime) {

        if (dateTime == null) {

            return "-";
        }

        return dateTime.format(DATE_FORMATTER);
    }

    // ==========================================
    // FORMAT LEAVE PERIOD
    // ==========================================

    private String formatLeavePeriod(
            EmployeeLeaveRequest request) {

        return formatDate(request.getStartDateTime())

                + " - "

                + formatDate(request.getEndDateTime());
    }

    // ==========================================
    // CREATE OWNER NOTIFICATION
    // ==========================================

    private boolean createOwnerNotification(

            EmployeeLeaveRequest request,

            NotificationType type,

            String title,

            String message) {

        User recipient = resolveOwnerRecipient(request);

        if (recipient == null) {

            return false;
        }

        return notificationService.createNotification(

                recipient.getId(),

                type,

                title,

                message,

                NotificationReferenceType
                        .EMPLOYEE_LEAVE_REQUEST,

                request.getId());
    }

    // ==========================================
    // CREATE EMPLOYEE NOTIFICATION
    // ==========================================

    private boolean createEmployeeNotification(

            EmployeeLeaveRequest request,

            NotificationType type,

            String title,

            String message) {

        User recipient = resolveEmployeeRecipient(request);

        if (recipient == null) {

            return false;
        }

        return notificationService.createNotification(

                recipient.getId(),

                type,

                title,

                message,

                NotificationReferenceType
                        .EMPLOYEE_LEAVE_REQUEST,

                request.getId());
    }

    // ==========================================
    // NOTIFY REQUEST CREATED
    // ==========================================

    public boolean notifyRequestCreated(
            EmployeeLeaveRequest request) {

        if (!isValidRequest(request)) {

            return false;
        }

        String title = "Yeni izin talebi";

        String message =

                request.getEmployee().getName()

                + " yeni bir izin talebi olusturdu."

                + " Izin araligi: "

                + formatLeavePeriod(request);

        return createOwnerNotification(

                request,

                NotificationType.LEAVE_REQUEST_CREATED,

                title,

                message);
    }

    // ==========================================
    // NOTIFY REQUEST UPDATED
    // ==========================================

    public boolean notifyRequestUpdated(
            EmployeeLeaveRequest request) {

        if (!isValidRequest(request)) {

            return false;
        }

        String title = "Izin talebi guncellendi";

        String message =

                request.getEmployee().getName()

                + " izin talebini guncelledi."

                + " Yeni izin araligi: "

                + formatLeavePeriod(request);

        return createOwnerNotification(

                request,

                NotificationType.LEAVE_REQUEST_UPDATED,

                title,

                message);
    }

    // ==========================================
    // NOTIFY REQUEST CANCELLED
    // ==========================================

    public boolean notifyRequestCancelled(
            EmployeeLeaveRequest request) {

        if (!isValidRequest(request)) {

            return false;
        }

        String title = "Izin talebi iptal edildi";

        String message =

                request.getEmployee().getName()

                + " izin talebini iptal etti."

                + " Izin araligi: "

                + formatLeavePeriod(request);

        return createOwnerNotification(

                request,

                NotificationType.LEAVE_REQUEST_CANCELLED,

                title,

                message);
    }

    // ==========================================
    // NOTIFY REQUEST APPROVED
    // ==========================================

    public boolean notifyRequestApproved(
            EmployeeLeaveRequest request) {

        if (!isValidRequest(request)) {

            return false;
        }

        String title = "Izin talebiniz onaylandi";

        String message =

                "Izin talebiniz isletme sahibi "

                + "tarafindan onaylandi."

                + " Izin araligi: "

                + formatLeavePeriod(request);

        return createEmployeeNotification(

                request,

                NotificationType.LEAVE_REQUEST_APPROVED,

                title,

                message);
    }

    // ==========================================
    // NOTIFY REQUEST REJECTED
    // ==========================================

    public boolean notifyRequestRejected(
            EmployeeLeaveRequest request) {

        if (!isValidRequest(request)) {

            return false;
        }

        String title = "Izin talebiniz reddedildi";

        String message =

                "Izin talebiniz isletme sahibi "

                + "tarafindan reddedildi."

                + " Izin araligi: "

                + formatLeavePeriod(request)

                + ". Detaylari izin talepleri "

                + "ekranindan inceleyebilirsiniz.";

        return createEmployeeNotification(

                request,

                NotificationType.LEAVE_REQUEST_REJECTED,

                title,

                message);
    }
}