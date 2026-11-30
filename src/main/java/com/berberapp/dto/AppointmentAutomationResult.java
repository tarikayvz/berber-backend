package com.berberapp.dto;

public class AppointmentAutomationResult {

    private final int cancelledAppointments;

    private final int noShowAppointments;

    private final long overdueAppointments;

    private final int skippedAppointments;

    private final int failedAppointments;

    public AppointmentAutomationResult(
            int cancelledAppointments,
            int noShowAppointments,
            long overdueAppointments,
            int skippedAppointments,
            int failedAppointments) {

        this.cancelledAppointments =
                cancelledAppointments;

        this.noShowAppointments =
                noShowAppointments;

        this.overdueAppointments =
                overdueAppointments;

        this.skippedAppointments =
                skippedAppointments;

        this.failedAppointments =
                failedAppointments;
    }

    public int getCancelledAppointments() {
        return cancelledAppointments;
    }

    public int getNoShowAppointments() {
        return noShowAppointments;
    }

    public long getOverdueAppointments() {
        return overdueAppointments;
    }

    public int getSkippedAppointments() {
        return skippedAppointments;
    }

    public int getFailedAppointments() {
        return failedAppointments;
    }

    public int getTotalUpdatedAppointments() {

        return cancelledAppointments
                + noShowAppointments;
    }

    public boolean hasActivity() {

        return getTotalUpdatedAppointments() > 0
                || overdueAppointments > 0
                || skippedAppointments > 0
                || failedAppointments > 0;
    }

    public boolean hasFailures() {

        return failedAppointments > 0;
    }
}