
package com.berberapp.repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.berberapp.entity.EmployeeWorkingHours;

public interface EmployeeWorkingHoursRepository
        extends JpaRepository<EmployeeWorkingHours, Long> {

    List<EmployeeWorkingHours> findByEmployeeId(
            Long employeeId);

    Optional<EmployeeWorkingHours> findByEmployeeIdAndDayOfWeek(
            Long employeeId,
            DayOfWeek dayOfWeek);

    List<EmployeeWorkingHours> findByEmployeeIdAndWorkingDayTrue(
            Long employeeId);

    boolean existsByEmployeeIdAndDayOfWeek(
            Long employeeId,
            DayOfWeek dayOfWeek);
}
