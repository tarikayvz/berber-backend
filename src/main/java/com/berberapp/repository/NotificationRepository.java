package com.berberapp.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.berberapp.entity.Notification;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // ==========================================
    // LIST ALL NOTIFICATIONS
    // ==========================================

    Page<Notification>
            findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(
                    Long recipientId,
                    Pageable pageable);

    // ==========================================
    // LIST UNREAD NOTIFICATIONS
    // ==========================================

    Page<Notification>
            findByRecipientIdAndDeletedFalseAndReadFalseOrderByCreatedAtDescIdDesc(
                    Long recipientId,
                    Pageable pageable);

    // ==========================================
    // GET NOTIFICATION BY ID AND RECIPIENT
    // ==========================================

    Optional<Notification>
            findByIdAndRecipientIdAndDeletedFalse(
                    Long id,
                    Long recipientId);

    // ==========================================
    // COUNT UNREAD NOTIFICATIONS
    // ==========================================

    long countByRecipientIdAndDeletedFalseAndReadFalse(
            Long recipientId);

    // ==========================================
    // DEDUPLICATION CHECK
    // ==========================================

    boolean existsByDeduplicationKey(
            String deduplicationKey);

    Optional<Notification> findByDeduplicationKey(
            String deduplicationKey);

    // ==========================================
    // MARK SINGLE NOTIFICATION AS READ
    // ==========================================

    @Modifying(
        flushAutomatically = true,
        clearAutomatically = true
    )
    @Query("""
        UPDATE Notification n
        SET n.read = true,
            n.readAt = :readAt
        WHERE n.id = :notificationId
          AND n.recipient.id = :recipientId
          AND n.deleted = false
          AND n.read = false
        """)
    int markAsRead(

            @Param("notificationId")
            Long notificationId,

            @Param("recipientId")
            Long recipientId,

            @Param("readAt")
            LocalDateTime readAt);

    // ==========================================
    // MARK ALL NOTIFICATIONS AS READ
    // ==========================================

    @Modifying(
        flushAutomatically = true,
        clearAutomatically = true
    )
    @Query("""
        UPDATE Notification n
        SET n.read = true,
            n.readAt = :readAt
        WHERE n.recipient.id = :recipientId
          AND n.deleted = false
          AND n.read = false
        """)
    int markAllAsRead(

            @Param("recipientId")
            Long recipientId,

            @Param("readAt")
            LocalDateTime readAt);

    // ==========================================
    // SOFT DELETE NOTIFICATION
    // ==========================================

    @Modifying(
        flushAutomatically = true,
        clearAutomatically = true
    )
    @Query("""
        UPDATE Notification n
        SET n.deleted = true,
            n.deletedAt = :deletedAt
        WHERE n.id = :notificationId
          AND n.recipient.id = :recipientId
          AND n.deleted = false
        """)
    int softDelete(

            @Param("notificationId")
            Long notificationId,

            @Param("recipientId")
            Long recipientId,

            @Param("deletedAt")
            LocalDateTime deletedAt);

    // ==========================================
    // ATOMIC NOTIFICATION INSERT
    // ==========================================

    @Modifying(flushAutomatically = true)
    @Query(
        value = """
            INSERT INTO notifications (

                recipient_id,
                type,
                title,
                message,
                reference_type,
                reference_id,
                is_read,
                read_at,
                deleted,
                deleted_at,
                deduplication_key,
                created_at

            )
            VALUES (

                :recipientId,
                :type,
                :title,
                :message,
                :referenceType,
                :referenceId,
                false,
                NULL,
                false,
                NULL,
                :deduplicationKey,
                :createdAt

            )
            ON CONFLICT (deduplication_key)
            DO NOTHING
            """,
        nativeQuery = true
    )
    int insertNotificationIfAbsent(

            @Param("recipientId")
            Long recipientId,

            @Param("type")
            String type,

            @Param("title")
            String title,

            @Param("message")
            String message,

            @Param("referenceType")
            String referenceType,

            @Param("referenceId")
            Long referenceId,

            @Param("deduplicationKey")
            String deduplicationKey,

            @Param("createdAt")
            LocalDateTime createdAt);
}