package com.berberapp.projection;

import java.math.BigDecimal;

public interface EmployeeAppointmentStatisticsProjection {

    Long getTotalAppointments();

    Long getPendingAppointments();

    Long getConfirmedAppointments();

    Long getInProgressAppointments();

    Long getCompletedAppointments();

    Long getCancelledAppointments();

    Long getRejectedAppointments();

    Long getNoShowAppointments();

    BigDecimal getExpectedRevenue();

    BigDecimal getCompletedRevenue();
}