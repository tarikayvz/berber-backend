package com.berberapp.projection;

import java.time.LocalDate;

public interface EmployeeDailyStatisticsProjection
        extends EmployeeAppointmentStatisticsProjection {

    LocalDate getDate();
}