package com.berberapp.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import com.berberapp.enums.LeaveRequestStatus;

class LeaveRequestStatisticsResponseTest {

    // ==========================================
    // HELPER METHOD
    // ==========================================

    private void assertStatistics(
            LeaveRequestStatisticsResponse response,
            long pending,
            long approved,
            long rejected,
            long cancelled) {

        assertNotNull(response);

        assertAll(
                () -> assertEquals(
                        pending,
                        response.getPendingRequests()),

                () -> assertEquals(
                        approved,
                        response.getApprovedRequests()),

                () -> assertEquals(
                        rejected,
                        response.getRejectedRequests()),

                () -> assertEquals(
                        cancelled,
                        response.getCancelledRequests()),

                () -> assertEquals(
                        pending + approved + rejected + cancelled,
                        response.getTotalRequests())
        );
    }

    // ==========================================
    // 1. CONSTRUCTOR TESTS
    // ==========================================

    @Test
    void shouldCreateStatisticsWithAllStatuses() {

        LeaveRequestStatisticsResponse response =
                new LeaveRequestStatisticsResponse(
                        8L,
                        32L,
                        5L,
                        3L
                );

        assertStatistics(response, 8L, 32L, 5L, 3L);
    }

    @Test
    void shouldCalculateTotalRequests() {

        LeaveRequestStatisticsResponse response =
                new LeaveRequestStatisticsResponse(
                        10L,
                        20L,
                        30L,
                        40L
                );

        assertEquals(100L, response.getTotalRequests());
    }

    @Test
    void shouldAcceptZeroCounts() {

        LeaveRequestStatisticsResponse response =
                new LeaveRequestStatisticsResponse(
                        0L, 0L, 0L, 0L
                );

        assertStatistics(response, 0L, 0L, 0L, 0L);
    }

    @ParameterizedTest
    @CsvSource({
            "-1, 0, 0, 0",
            "0, -1, 0, 0",
            "0, 0, -1, 0",
            "0, 0, 0, -1"
    })
    void shouldRejectNegativeCounts(
            long pending,
            long approved,
            long rejected,
            long cancelled) {

        assertThrows(
                IllegalArgumentException.class,
                () -> new LeaveRequestStatisticsResponse(
                        pending,
                        approved,
                        rejected,
                        cancelled
                )
        );
    }

    // ==========================================
    // 2. EMPTY STATISTICS
    // ==========================================

    @Test
    void shouldReturnEmptyStatistics() {

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse.empty();

        assertStatistics(response, 0L, 0L, 0L, 0L);
    }

    @Test
    void shouldHandleNullGroupedResults() {

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(null);

        assertStatistics(response, 0L, 0L, 0L, 0L);
    }

    @Test
    void shouldHandleEmptyGroupedResults() {

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(List.of());

        assertStatistics(response, 0L, 0L, 0L, 0L);
    }

    // ==========================================
    // 3. GROUPED QUERY RESULTS
    // ==========================================

    @Test
    void shouldMapAllGroupedStatuses() {

        List<Object[]> results = List.of(

                new Object[]{
                        LeaveRequestStatus.PENDING, 8L
                },

                new Object[]{
                        LeaveRequestStatus.APPROVED, 32L
                },

                new Object[]{
                        LeaveRequestStatus.REJECTED, 5L
                },

                new Object[]{
                        LeaveRequestStatus.CANCELLED, 3L
                }
        );

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(results);

        assertStatistics(response, 8L, 32L, 5L, 3L);
    }

    @ParameterizedTest
    @EnumSource(LeaveRequestStatus.class)
    void shouldMapIndividualStatus(
            LeaveRequestStatus status) {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{status, 5L}
        );

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(results);

        assertStatistics(
                response,
                status == LeaveRequestStatus.PENDING ? 5L : 0L,
                status == LeaveRequestStatus.APPROVED ? 5L : 0L,
                status == LeaveRequestStatus.REJECTED ? 5L : 0L,
                status == LeaveRequestStatus.CANCELLED ? 5L : 0L
        );
    }

    @Test
    void shouldFillMissingStatusesWithZero() {

        List<Object[]> results = List.of(

                new Object[]{
                        LeaveRequestStatus.PENDING, 4L
                },

                new Object[]{
                        LeaveRequestStatus.APPROVED, 7L
                }
        );

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(results);

        assertStatistics(response, 4L, 7L, 0L, 0L);
    }

    @Test
    void shouldHandleUnorderedGroupedResults() {

        List<Object[]> results = List.of(

                new Object[]{
                        LeaveRequestStatus.CANCELLED, 2L
                },

                new Object[]{
                        LeaveRequestStatus.REJECTED, 3L
                },

                new Object[]{
                        LeaveRequestStatus.APPROVED, 10L
                },

                new Object[]{
                        LeaveRequestStatus.PENDING, 5L
                }
        );

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(results);

        assertStatistics(response, 5L, 10L, 3L, 2L);
    }

    @Test
    void shouldAccumulateDuplicateStatusRows() {

        List<Object[]> results = List.of(

                new Object[]{
                        LeaveRequestStatus.PENDING, 3L
                },

                new Object[]{
                        LeaveRequestStatus.PENDING, 7L
                },

                new Object[]{
                        LeaveRequestStatus.APPROVED, 5L
                }
        );

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(results);

        assertStatistics(response, 10L, 5L, 0L, 0L);
    }

    @Test
    void shouldAcceptDifferentNumericTypes() {

        List<Object[]> results = List.of(

                new Object[]{
                        LeaveRequestStatus.PENDING, 5
                },

                new Object[]{
                        LeaveRequestStatus.APPROVED, 10L
                },

                new Object[]{
                        LeaveRequestStatus.REJECTED, (short) 3
                },

                new Object[]{
                        LeaveRequestStatus.CANCELLED, (byte) 2
                }
        );

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(results);

        assertStatistics(response, 5L, 10L, 3L, 2L);
    }

    @Test
    void shouldSupportCountsLargerThanIntegerMaxValue() {

        List<Object[]> results = List.of(

                new Object[]{
                        LeaveRequestStatus.PENDING,
                        3_000_000_000L
                },

                new Object[]{
                        LeaveRequestStatus.APPROVED,
                        4_000_000_000L
                }
        );

        LeaveRequestStatisticsResponse response =
                LeaveRequestStatisticsResponse
                        .fromGroupedResults(results);

        assertStatistics(
                response,
                3_000_000_000L,
                4_000_000_000L,
                0L,
                0L
        );
    }

    // ==========================================
    // 4. INVALID GROUPED RESULTS
    // ==========================================

    @Test
    void shouldRejectNullRow() {

        List<Object[]> results =
                Collections.singletonList(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectEmptyRow() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{}
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectRowWithMissingCount() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{
                        LeaveRequestStatus.PENDING
                }
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectRowWithExtraColumn() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{
                        LeaveRequestStatus.PENDING,
                        5L,
                        "EXTRA"
                }
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectNullStatus() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{null, 5L}
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectInvalidStatusType() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{"PENDING", 5L}
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectNullCount() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{
                        LeaveRequestStatus.PENDING,
                        null
                }
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectNonNumericCount() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{
                        LeaveRequestStatus.PENDING,
                        "5"
                }
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }

    @Test
    void shouldRejectNegativeGroupedCount() {

        List<Object[]> results = List.<Object[]>of(
                new Object[]{
                        LeaveRequestStatus.PENDING,
                        -5L
                }
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> LeaveRequestStatisticsResponse
                        .fromGroupedResults(results)
        );
    }
}