package com.berberapp.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.berberapp.config.OpenApiConfig;

import com.berberapp.dto.NotificationResponse;
import com.berberapp.dto.NotificationPageResponse;
import com.berberapp.dto.NotificationUnreadCountResponse;

import com.berberapp.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
@Tag(
    name = "Notifications",
    description = """
        Notification management operations
        for authenticated users.

        Allows users to retrieve their notifications,
        list unread notifications, retrieve unread counts,
        mark notifications as read and delete notifications.

        All endpoints require JWT authentication.

        No specific user role is required.
        """
)
@SecurityRequirement(
    name = OpenApiConfig.SECURITY_SCHEME_NAME
)
public class NotificationController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final NotificationService
        notificationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public NotificationController(
            NotificationService notificationService) {

        this.notificationService =
            notificationService;
    }

    // ==========================================
    // GET ALL NOTIFICATIONS
    // GET /api/notifications
    // ==========================================

    @Operation(
        summary = "Get my notifications",
        description = """
            Returns a paginated list of notifications
            belonging to the authenticated user.

            Pagination is controlled using the
            page and size query parameters.

            Default page: 0.
            Default page size: 20.

            User identity is obtained from
            the authenticated security context.

            Notification retrieval and pagination
            rules are handled by the service layer.

            Authentication is required.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Notifications retrieved successfully"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        )
    })
    @GetMapping
    public ResponseEntity<NotificationPageResponse>
            getNotifications(

                @Parameter(
                    description = "Requested page index",
                    required = false,
                    example = "0",
                    schema = @Schema(
                        defaultValue = "0"
                    )
                )
                @RequestParam(
                    name = "page",
                    defaultValue = "0"
                )
                int page,

                @Parameter(
                    description = "Requested number of notifications per page",
                    required = false,
                    example = "20",
                    schema = @Schema(
                        defaultValue = "20"
                    )
                )
                @RequestParam(
                    name = "size",
                    defaultValue = "20"
                )
                int size,

                @Parameter(hidden = true)
                Authentication authentication) {

        NotificationPageResponse response =
            notificationService.getNotifications(
                authentication.getName(),
                page,
                size);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET UNREAD NOTIFICATIONS
    // GET /api/notifications/unread
    // ==========================================

    @Operation(
        summary = "Get my unread notifications",
        description = """
            Returns a paginated list of unread
            notifications belonging to the
            authenticated user.

            Pagination is controlled using the
            page and size query parameters.

            Default page: 0.
            Default page size: 20.

            User identity is obtained from
            the authenticated security context.

            Unread notification filtering and
            pagination are handled by the service layer.

            Authentication is required.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Unread notifications retrieved successfully"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        )
    })
    @GetMapping("/unread")
    public ResponseEntity<NotificationPageResponse>
            getUnreadNotifications(

                @Parameter(
                    description = "Requested page index",
                    required = false,
                    example = "0",
                    schema = @Schema(
                        defaultValue = "0"
                    )
                )
                @RequestParam(
                    name = "page",
                    defaultValue = "0"
                )
                int page,

                @Parameter(
                    description = "Requested number of unread notifications per page",
                    required = false,
                    example = "20",
                    schema = @Schema(
                        defaultValue = "20"
                    )
                )
                @RequestParam(
                    name = "size",
                    defaultValue = "20"
                )
                int size,

                @Parameter(hidden = true)
                Authentication authentication) {

        NotificationPageResponse response =
            notificationService.getUnreadNotifications(
                authentication.getName(),
                page,
                size);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET UNREAD COUNT
    // GET /api/notifications/unread-count
    // ==========================================

    @Operation(
        summary = "Get my unread notification count",
        description = """
            Returns the number of unread notifications
            belonging to the authenticated user.

            This endpoint can be used by client
            applications to display notification badges
            and unread notification indicators.

            User identity is obtained from
            the authenticated security context.

            No additional request parameters are required.

            Authentication is required.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Unread notification count retrieved successfully"
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        )
    })
    @GetMapping("/unread-count")
    public ResponseEntity<NotificationUnreadCountResponse>
            getUnreadCount(

                @Parameter(hidden = true)
                Authentication authentication) {

        NotificationUnreadCountResponse response =
            notificationService.getUnreadCount(
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET NOTIFICATION BY ID
    // GET /api/notifications/{notificationId}
    // ==========================================

    @Operation(
        summary = "Get my notification by ID",
        description = """
            Returns detailed information about
            the specified notification.

            Notification ID must be provided
            as a path parameter.

            User identity is obtained from
            the authenticated security context.

            Notification ownership and access
            checks are handled by the service layer.

            Authentication is required.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Notification retrieved successfully"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        ),

        @ApiResponse(
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        )
    })
    @GetMapping("/{notificationId}")
    public ResponseEntity<NotificationResponse>
            getNotificationById(

                @Parameter(
                    description = "Unique ID of the notification",
                    required = true,
                    example = "1"
                )
                @PathVariable("notificationId")
                Long notificationId,

                @Parameter(hidden = true)
                Authentication authentication) {

        NotificationResponse response =
            notificationService.getNotificationById(
                notificationId,
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // MARK NOTIFICATION AS READ
    // PATCH /api/notifications/{notificationId}/read
    // ==========================================

    @Operation(
        summary = "Mark my notification as read",
        description = """
            Marks the specified notification
            as read for the authenticated user.

            Notification ID must be provided
            as a path parameter.

            User identity is obtained from
            the authenticated security context.

            Notification ownership and read status
            update rules are handled by the service layer.

            Returns the updated notification information.

            Authentication is required.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Notification marked as read successfully"
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        ),

        @ApiResponse(
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        )
    })
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse>
            markAsRead(

                @Parameter(
                    description = "Unique ID of the notification",
                    required = true,
                    example = "1"
                )
                @PathVariable("notificationId")
                Long notificationId,

                @Parameter(hidden = true)
                Authentication authentication) {

        NotificationResponse response =
            notificationService.markAsRead(
                notificationId,
                authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // MARK ALL NOTIFICATIONS AS READ
    // PATCH /api/notifications/read-all
    // ==========================================

    @Operation(
        summary = "Mark all my notifications as read",
        description = """
            Marks unread notifications belonging
            to the authenticated user as read.

            Returns the number of notifications
            updated by the operation.

            User identity is obtained from
            the authenticated security context.

            Bulk notification update rules
            are handled by the service layer.

            No request body or additional
            request parameters are required.

            Authentication is required.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "200",
            description = "Notifications marked as read successfully",
            content = @Content(
                mediaType = "application/json",
                examples = @ExampleObject(
                    name = "Updated notification count",
                    value = """
                        {
                            "updatedCount": 5
                        }
                        """
                )
            )
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        )
    })
    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>>
            markAllAsRead(

                @Parameter(hidden = true)
                Authentication authentication) {

        int updatedCount =
            notificationService.markAllAsRead(
                authentication.getName());

        return ResponseEntity.ok(
            Map.of(
                "updatedCount",
                updatedCount));
    }

    // ==========================================
    // DELETE NOTIFICATION
    // DELETE /api/notifications/{notificationId}
    // ==========================================

    @Operation(
        summary = "Delete my notification",
        description = """
            Deletes the specified notification
            belonging to the authenticated user.

            Notification ID must be provided
            as a path parameter.

            User identity is obtained from
            the authenticated security context.

            Notification ownership and deletion
            rules are handled by the service layer.

            Returns HTTP 204 No Content
            after successful deletion.

            Authentication is required.
            """
    )
    @ApiResponses(value = {

        @ApiResponse(
            responseCode = "204",
            description = "Notification deleted successfully",
            content = @Content
        ),

        @ApiResponse(
            responseCode = "400",
            ref = OpenApiConfig.BAD_REQUEST_REF
        ),

        @ApiResponse(
            responseCode = "401",
            ref = OpenApiConfig.UNAUTHORIZED_REF
        ),

        @ApiResponse(
            responseCode = "403",
            ref = OpenApiConfig.FORBIDDEN_REF
        ),

        @ApiResponse(
            responseCode = "500",
            ref = OpenApiConfig.INTERNAL_SERVER_ERROR_REF
        ),

        @ApiResponse(
            responseCode = "404",
            ref = OpenApiConfig.NOT_FOUND_REF
        )
    })
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void>
            deleteNotification(

                @Parameter(
                    description = "Unique ID of the notification",
                    required = true,
                    example = "1"
                )
                @PathVariable("notificationId")
                Long notificationId,

                @Parameter(hidden = true)
                Authentication authentication) {

        notificationService.deleteNotification(
            notificationId,
            authentication.getName());

        return ResponseEntity.noContent().build();
    }
}