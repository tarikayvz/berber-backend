package com.berberapp.dto;

import java.util.List;

import org.springframework.data.domain.Page;

import com.berberapp.entity.Notification;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "NotificationPageResponse",
    description = """
        Paginated response containing notifications
        for the authenticated user.

        Includes notification content, pagination
        metadata, total element and page counts,
        navigation information and page status.

        Page numbering starts from zero.
        """
)
public class NotificationPageResponse {

    // ==========================================
    // NOTIFICATION CONTENT
    // ==========================================

    @ArraySchema(
        arraySchema = @Schema(
            description = """
                List of notifications contained
                in the current page.

                May be empty when no notifications
                are available for the requested page.
                """,
            accessMode = Schema.AccessMode.READ_ONLY
        ),
        schema = @Schema(
            implementation = NotificationResponse.class
        )
    )
    private final List<NotificationResponse> content;

    // ==========================================
    // PAGINATION INFORMATION
    // ==========================================

    @Schema(
        description = """
            Zero-based index of the current page.

            The first page has index zero.
            """,
        example = "0",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final int page;

    @Schema(
        description = """
            Configured size of the current page.

            Represents the page capacity, not
            necessarily the number of notifications
            returned in the current page.
            """,
        example = "20",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final int size;

    @Schema(
        description = """
            Total number of notifications matching
            the current query across all pages.
            """,
        example = "47",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long totalElements;

    @Schema(
        description = """
            Total number of pages available
            for the current query.
            """,
        example = "3",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final int totalPages;

    @Schema(
        description = """
            Actual number of notifications contained
            in the current page.

            May be smaller than the configured
            page size.
            """,
        example = "20",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final int numberOfElements;

    // ==========================================
    // PAGE STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the current page
            is the first page.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean first;

    @Schema(
        description = """
            Indicates whether the current page
            is the last page.
            """,
        example = "false",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean last;

    @Schema(
        description = """
            Indicates whether another page
            is available after the current page.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean hasNext;

    @Schema(
        description = """
            Indicates whether a previous page
            is available before the current page.
            """,
        example = "false",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean hasPrevious;

    @Schema(
        description = """
            Indicates whether the current page
            contains no notifications.
            """,
        example = "false",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean empty;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public NotificationPageResponse(
            Page<Notification> notificationPage) {

        this.content =
                notificationPage.getContent()
                        .stream()
                        .map(NotificationResponse::new)
                        .toList();

        this.page =
                notificationPage.getNumber();

        this.size =
                notificationPage.getSize();

        this.totalElements =
                notificationPage.getTotalElements();

        this.totalPages =
                notificationPage.getTotalPages();

        this.numberOfElements =
                notificationPage.getNumberOfElements();

        this.first =
                notificationPage.isFirst();

        this.last =
                notificationPage.isLast();

        this.hasNext =
                notificationPage.hasNext();

        this.hasPrevious =
                notificationPage.hasPrevious();

        this.empty =
                notificationPage.isEmpty();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public List<NotificationResponse> getContent() {

        return content;
    }

    public int getPage() {

        return page;
    }

    public int getSize() {

        return size;
    }

    public long getTotalElements() {

        return totalElements;
    }

    public int getTotalPages() {

        return totalPages;
    }

    public int getNumberOfElements() {

        return numberOfElements;
    }

    public boolean isFirst() {

        return first;
    }

    public boolean isLast() {

        return last;
    }

    public boolean isHasNext() {

        return hasNext;
    }

    public boolean isHasPrevious() {

        return hasPrevious;
    }

    public boolean isEmpty() {

        return empty;
    }
}