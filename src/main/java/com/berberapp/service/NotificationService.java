package com.berberapp.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.NotificationResponse;
import com.berberapp.dto.NotificationPageResponse;
import com.berberapp.dto.NotificationUnreadCountResponse;

import com.berberapp.entity.Notification;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

@Service
public class NotificationService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final int MAX_PAGE_SIZE = 100;

    private static final int MAX_PAGE_NUMBER = 10000;

    private static final int MAX_TITLE_LENGTH = 255;

    private static final int MAX_MESSAGE_LENGTH = 2000;

    private static final int MAX_DEDUPLICATION_KEY_LENGTH = 255;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final NotificationRepository
            notificationRepository;

    private final UserRepository
            userRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public NotificationService(

            NotificationRepository notificationRepository,

            UserRepository userRepository) {

        this.notificationRepository =
                notificationRepository;

        this.userRepository =
                userRepository;
    }

    // ==========================================
    // CURRENT USER
    // ==========================================

    private User getCurrentUser(String email) {

        if (email == null || email.isBlank()) {

            throw new UnauthorizedException(
                    "USER_NOT_FOUND",
                    "Authenticated user could not be found.");
        }

        return userRepository
                .findByEmail(email)

                .orElseThrow(() ->
                        new UnauthorizedException(
                                "USER_NOT_FOUND",
                                "Authenticated user could not be found."));
    }

    // ==========================================
    // VALIDATE NOTIFICATION ID
    // ==========================================

    private void validateNotificationId(
            Long notificationId) {

        if (notificationId == null
                || notificationId <= 0) {

            throw new BadRequestException(
                    "INVALID_NOTIFICATION_ID",
                    "Notification ID must be positive.");
        }
    }

    // ==========================================
    // GET OWNED NOTIFICATION
    // ==========================================

    private Notification getOwnedNotification(

            Long notificationId,

            Long recipientId) {

        validateNotificationId(notificationId);

        return notificationRepository

                .findByIdAndRecipientIdAndDeletedFalse(
                        notificationId,
                        recipientId)

                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "NOTIFICATION_NOT_FOUND",
                                "Notification could not be found."));
    }

    // ==========================================
    // PAGINATION VALIDATION
    // ==========================================

    private Pageable createPageable(

            int page,

            int size) {

        if (page < 0 || page > MAX_PAGE_NUMBER) {

            throw new BadRequestException(
                    "INVALID_PAGE_NUMBER",
                    "Page number must be between 0 and "
                            + MAX_PAGE_NUMBER + ".");
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {

            throw new BadRequestException(
                    "INVALID_PAGE_SIZE",
                    "Page size must be between 1 and "
                            + MAX_PAGE_SIZE + ".");
        }

        return PageRequest.of(page, size);
    }

    // ==========================================
    // VALIDATE NOTIFICATION CONTENT
    // ==========================================

    private void validateNotificationContent(

            Long recipientId,

            NotificationType type,

            String title,

            String message) {

        if (recipientId == null
                || recipientId <= 0) {

            throw new BadRequestException(
                    "INVALID_RECIPIENT_ID",
                    "Recipient ID must be positive.");
        }

        if (type == null) {

            throw new BadRequestException(
                    "NOTIFICATION_TYPE_REQUIRED",
                    "Notification type is required.");
        }

        if (title == null || title.isBlank()) {

            throw new BadRequestException(
                    "NOTIFICATION_TITLE_REQUIRED",
                    "Notification title is required.");
        }

        if (title.trim().length() > MAX_TITLE_LENGTH) {

            throw new BadRequestException(
                    "INVALID_NOTIFICATION_TITLE",
                    "Notification title cannot exceed "
                            + MAX_TITLE_LENGTH
                            + " characters.");
        }

        if (message == null || message.isBlank()) {

            throw new BadRequestException(
                    "NOTIFICATION_MESSAGE_REQUIRED",
                    "Notification message is required.");
        }

        if (message.trim().length() > MAX_MESSAGE_LENGTH) {

            throw new BadRequestException(
                    "INVALID_NOTIFICATION_MESSAGE",
                    "Notification message cannot exceed "
                            + MAX_MESSAGE_LENGTH
                            + " characters.");
        }
    }

    // ==========================================
    // VALIDATE REFERENCE
    // ==========================================

    private void validateReference(

            NotificationType type,
            NotificationReferenceType referenceType,
            Long referenceId) {

        // Referans tipi ve ID birlikte bulunmali

        if ((referenceType == null)
                != (referenceId == null)) {

            throw new BadRequestException(
                    "INVALID_NOTIFICATION_REFERENCE",
                    "Reference type and reference ID "
                            + "must be provided together.");
        }

        // Referans ID pozitif olmali

        if (referenceId != null && referenceId <= 0) {

            throw new BadRequestException(
                    "INVALID_REFERENCE_ID",
                    "Reference ID must be positive.");
        }

        // Randevu bildirimleri

        if (type.name().startsWith("APPOINTMENT_")) {

            if (referenceType
                    != NotificationReferenceType.APPOINTMENT) {

                throw new BadRequestException(
                        "INVALID_NOTIFICATION_REFERENCE",
                        "Appointment notifications must "
                                + "reference an appointment.");
            }
        }

        // Berber basvuru bildirimleri

        if (type.name().startsWith("BARBER_APPLICATION_")) {

            if (referenceType
                    != NotificationReferenceType.BARBER_APPLICATION) {

                throw new BadRequestException(
                        "INVALID_NOTIFICATION_REFERENCE",
                        "Application notifications must "
                                + "reference a barber application.");
            }
        }

        // Calisan bildirimleri

        if (type.name().startsWith("EMPLOYEE_")) {

            if (referenceType == null || referenceId == null) {

                throw new BadRequestException(
                        "INVALID_NOTIFICATION_REFERENCE",
                        "Employee notifications must "
                                + "have a reference.");
            }

            boolean validReference = switch (type) {

                case EMPLOYEE_WORKING_HOURS_UPDATED ->

                    referenceType
                        == NotificationReferenceType.EMPLOYEE_WORKING_HOURS

                    || referenceType
                        == NotificationReferenceType.EMPLOYEE;

                case EMPLOYEE_LEAVE_CREATED,
                     EMPLOYEE_LEAVE_UPDATED,
                     EMPLOYEE_LEAVE_DELETED ->

                    referenceType
                        == NotificationReferenceType.EMPLOYEE_LEAVE;

                case EMPLOYEE_SERVICE_ASSIGNED,
                     EMPLOYEE_SERVICE_REMOVED ->

                    referenceType
                        == NotificationReferenceType.BARBER_SERVICE;

                case EMPLOYEE_PROFILE_UPDATED ->

                    referenceType
                        == NotificationReferenceType.EMPLOYEE;

                default -> false;
            };

            if (!validReference) {

                throw new BadRequestException(
                        "INVALID_NOTIFICATION_REFERENCE",
                        "Invalid reference type "
                                + "for employee notification.");
            }
        }
     // Leave request notifications must reference
     // an employee leave request.

     if (type.name().startsWith("LEAVE_REQUEST_")) {

         if (referenceType
                 != NotificationReferenceType.EMPLOYEE_LEAVE_REQUEST) {

             throw new BadRequestException(
                     "INVALID_NOTIFICATION_REFERENCE",
                     "Leave request notifications must "
                             + "reference an employee leave request.");
         }
     }
    }

    // ==========================================
    // GENERATE DEDUPLICATION KEY
    // ==========================================

    private String generateDeduplicationKey(

            Long recipientId,

            NotificationType type,

            NotificationReferenceType referenceType,

            Long referenceId) {

        // ==========================================
        // SYSTEM ANNOUNCEMENTS
        // ==========================================

        if (type == NotificationType.SYSTEM_ANNOUNCEMENT) {

            return "SYSTEM:"
                    + UUID.randomUUID()
                    + ":USER:"
                    + recipientId;
        }

        // ==========================================
        // BASE DEDUPLICATION KEY
        // ==========================================

        String baseKey =

                referenceType.name()

                + ":"
                + referenceId

                + ":"
                + type.name()

                + ":USER:"
                + recipientId;

        // ==========================================
        // REPEATABLE EVENTS
        // ==========================================

        if (type.name().startsWith("EMPLOYEE_")

                || type == NotificationType.LEAVE_REQUEST_UPDATED) {

            return baseKey

                    + ":EVENT:"

                    + UUID.randomUUID();
        }

        // ==========================================
        // UNIQUE BUSINESS EVENTS
        // ==========================================

        return baseKey;
    }
    // ==========================================
    // VALIDATE DEDUPLICATION KEY
    // ==========================================

    private void validateDeduplicationKey(
            String deduplicationKey) {

        if (deduplicationKey == null
                || deduplicationKey.isBlank()) {

            throw new BadRequestException(
                    "DEDUPLICATION_KEY_REQUIRED",
                    "Deduplication key is required.");
        }

        if (deduplicationKey.length()
                > MAX_DEDUPLICATION_KEY_LENGTH) {

            throw new BadRequestException(
                    "INVALID_DEDUPLICATION_KEY",
                    "Deduplication key cannot exceed "
                            + MAX_DEDUPLICATION_KEY_LENGTH
                            + " characters.");
        }
    }

    // ==========================================
    // CREATE NOTIFICATION
    // ==========================================

    @Transactional(
        propagation = Propagation.REQUIRED,
        isolation = Isolation.READ_COMMITTED
    )
    public boolean createNotification(

            Long recipientId,

            NotificationType type,

            String title,

            String message,

            NotificationReferenceType referenceType,

            Long referenceId) {

        validateNotificationContent(
                recipientId,
                type,
                title,
                message);

        validateReference(
                type,
                referenceType,
                referenceId);

        if (!userRepository.existsById(recipientId)) {

            throw new ResourceNotFoundException(
                    "RECIPIENT_NOT_FOUND",
                    "Notification recipient could not be found.");
        }

        String deduplicationKey =
                generateDeduplicationKey(
                        recipientId,
                        type,
                        referenceType,
                        referenceId);

        validateDeduplicationKey(
                deduplicationKey);

        String referenceTypeValue =
                referenceType == null

                        ? null

                        : referenceType.name();

        int insertedRows =
                notificationRepository
                        .insertNotificationIfAbsent(

                                recipientId,

                                type.name(),

                                title.trim(),

                                message.trim(),

                                referenceTypeValue,

                                referenceId,

                                deduplicationKey,

                                LocalDateTime.now(ZONE_ID));

        return insertedRows == 1;
    }

    // ==========================================
    // GET ALL NOTIFICATIONS
    // ==========================================

    @Transactional(readOnly = true)
    public NotificationPageResponse getNotifications(

            String email,

            int page,

            int size) {

        User user = getCurrentUser(email);

        Pageable pageable =
                createPageable(page, size);

        Page<Notification> notifications =
                notificationRepository

                        .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(
                                user.getId(),
                                pageable);

        return new NotificationPageResponse(
                notifications);
    }

    // ==========================================
    // GET UNREAD NOTIFICATIONS
    // ==========================================

    @Transactional(readOnly = true)
    public NotificationPageResponse getUnreadNotifications(

            String email,

            int page,

            int size) {

        User user = getCurrentUser(email);

        Pageable pageable =
                createPageable(page, size);

        Page<Notification> notifications =
                notificationRepository

                        .findByRecipientIdAndDeletedFalseAndReadFalseOrderByCreatedAtDescIdDesc(
                                user.getId(),
                                pageable);

        return new NotificationPageResponse(
                notifications);
    }

    // ==========================================
    // GET UNREAD COUNT
    // ==========================================

    @Transactional(readOnly = true)
    public NotificationUnreadCountResponse getUnreadCount(
            String email) {

        User user = getCurrentUser(email);

        long unreadCount =
                notificationRepository

                        .countByRecipientIdAndDeletedFalseAndReadFalse(
                                user.getId());

        return new NotificationUnreadCountResponse(
                unreadCount);
    }

    // ==========================================
    // GET NOTIFICATION BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public NotificationResponse getNotificationById(

            Long notificationId,

            String email) {

        User user = getCurrentUser(email);

        Notification notification =
                getOwnedNotification(
                        notificationId,
                        user.getId());

        return new NotificationResponse(
                notification);
    }

    // ==========================================
    // MARK NOTIFICATION AS READ
    // ==========================================

    @Transactional(
        isolation = Isolation.READ_COMMITTED
    )
    public NotificationResponse markAsRead(

            Long notificationId,

            String email) {

        User user = getCurrentUser(email);

        Long recipientId = user.getId();

        validateNotificationId(notificationId);

        notificationRepository.markAsRead(

                notificationId,

                recipientId,

                LocalDateTime.now(ZONE_ID));

        Notification notification =
                getOwnedNotification(
                        notificationId,
                        recipientId);

        return new NotificationResponse(
                notification);
    }

    // ==========================================
    // MARK ALL NOTIFICATIONS AS READ
    // ==========================================

    @Transactional(
        isolation = Isolation.READ_COMMITTED
    )
    public int markAllAsRead(String email) {

        User user = getCurrentUser(email);

        return notificationRepository.markAllAsRead(

                user.getId(),

                LocalDateTime.now(ZONE_ID));
    }

    // ==========================================
    // DELETE NOTIFICATION
    // ==========================================

    @Transactional(
        isolation = Isolation.READ_COMMITTED
    )
    public void deleteNotification(

            Long notificationId,

            String email) {

        User user = getCurrentUser(email);

        validateNotificationId(notificationId);

        int deletedRows =
                notificationRepository.softDelete(

                        notificationId,

                        user.getId(),

                        LocalDateTime.now(ZONE_ID));

        if (deletedRows == 0) {

            throw new ResourceNotFoundException(
                    "NOTIFICATION_NOT_FOUND",
                    "Notification could not be found.");
        }
    }
    
}