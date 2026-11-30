package com.berberapp.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "NotificationUnreadCountResponse",
    description = """
        Response payload containing the total number
        of unread notifications for the authenticated
        user.

        Can be used by client applications to display
        notification badges and unread notification
        indicators.
        """
)
public class NotificationUnreadCountResponse {

    // ==========================================
    // FIELD
    // ==========================================

    @Schema(
        description = """
            Total number of unread notifications
            belonging to the authenticated user.

            A value of zero indicates that the user
            has no unread notifications.
            """,
        example = "5",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long unreadCount;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public NotificationUnreadCountResponse(

            long unreadCount) {

        this.unreadCount = unreadCount;
    }

    // ==========================================
    // GETTER
    // ==========================================

    public long getUnreadCount() {

        return unreadCount;
    }
}