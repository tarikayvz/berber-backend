package com.berberapp.service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.EmployeeWorkingHoursRequest;
import com.berberapp.dto.EmployeeWorkingHoursResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.UserRepository;

@Service
public class EmployeeWorkingHoursService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final List<AppointmentStatus>
            BLOCKING_STATUSES =
                List.copyOf(
                    AppointmentStatus.blockingStatuses());

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final EmployeeWorkingHoursRepository
            workingHoursRepository;

    private final EmployeeRepository
            employeeRepository;

    private final UserRepository
            userRepository;

    private final AppointmentRepository
            appointmentRepository;

    private final EmployeeNotificationService
            employeeNotificationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeWorkingHoursService(

            EmployeeWorkingHoursRepository
                    workingHoursRepository,

            EmployeeRepository employeeRepository,

            UserRepository userRepository,

            AppointmentRepository appointmentRepository,

            EmployeeNotificationService
                    employeeNotificationService) {

        this.workingHoursRepository =
                workingHoursRepository;

        this.employeeRepository =
                employeeRepository;

        this.userRepository =
                userRepository;

        this.appointmentRepository =
                appointmentRepository;

        this.employeeNotificationService =
                employeeNotificationService;
    }

    // ==========================================
    // ISLETME SAHIBINI GETIR
    // ==========================================

    private User getCurrentOwner(String email) {

        User user = userRepository.findByEmail(email)

            .orElseThrow(() ->

                new UnauthorizedException(

                    "USER_NOT_FOUND",

                    "Kullanici bulunamadi"));

        if (!"BARBER_OWNER".equals(user.getRole())) {

            throw new ForbiddenException(

                "OWNER_ROLE_REQUIRED",

                "Bu islem icin isletme sahibi olmalisiniz");
        }

        return user;
    }

    // ==========================================
    // ISLETMEYE AIT CALISANI GETIR
    // ==========================================

    private Employee getOwnedEmployee(

            Long employeeId,

            Long ownerId) {

        return employeeRepository

            .findByIdAndBarberShopOwnerId(

                employeeId,

                ownerId)

            .orElseThrow(() ->

                new ResourceNotFoundException(

                    "EMPLOYEE_NOT_FOUND",

                    "Calisan bulunamadi"));
    }

    // ==========================================
    // CALISANI KILITLE
    // ==========================================

    private Employee lockOwnedEmployee(

            Long employeeId,

            Long ownerId) {

        return employeeRepository

            .findOwnedEmployeeForUpdate(

                employeeId,

                ownerId)

            .orElseThrow(() ->

                new ResourceNotFoundException(

                    "EMPLOYEE_NOT_FOUND",

                    "Calisan bulunamadi"));
    }

    // ==========================================
    // CALISMA SAATLERINI DOGRULA
    // ==========================================

    private void validateWorkingHours(

            EmployeeWorkingHoursRequest request) {

        if (request == null) {

            throw new BadRequestException(

                "INVALID_REQUEST",

                "Calisma saati bilgileri zorunludur");
        }

        if (request.getDayOfWeek() == null) {

            throw new BadRequestException(

                "INVALID_WORKING_HOURS",

                "Haftanin gunu zorunludur");
        }

        if (request.getWorkingDay() == null) {

            throw new BadRequestException(

                "INVALID_WORKING_HOURS",

                "Calisma durumu zorunludur");
        }

        if (Boolean.TRUE.equals(
                request.getWorkingDay())) {

            if (request.getStartTime() == null

                    || request.getEndTime() == null) {

                throw new BadRequestException(

                    "INVALID_WORKING_HOURS",

                    "Baslangic ve bitis saatleri zorunludur");
            }

            if (!request.getStartTime()

                    .isBefore(request.getEndTime())) {

                throw new BadRequestException(

                    "INVALID_WORKING_HOURS",

                    "Baslangic saati bitis saatinden once olmalidir");
            }
        }
    }

    // ==========================================
    // HAFTALIK PROGRAMI DOGRULA
    // ==========================================

    private void validateWeeklySchedule(

            List<EmployeeWorkingHoursRequest> requests) {

        if (requests == null || requests.size() != 7) {

            throw new BadRequestException(

                "INVALID_WEEKLY_SCHEDULE",

                "Haftalik program 7 gun icermelidir");
        }

        Set<DayOfWeek> days =

            EnumSet.noneOf(DayOfWeek.class);

        for (EmployeeWorkingHoursRequest request
                : requests) {

            validateWorkingHours(request);

            if (!days.add(request.getDayOfWeek())) {

                throw new BadRequestException(

                    "DUPLICATE_WORKING_DAY",

                    "Ayni gun birden fazla kez gonderilemez");
            }
        }
    }

    // ==========================================
    // AKTIF RANDEVULARI GETIR
    // ==========================================

    private List<Appointment> getActiveAppointments(

            Long employeeId) {

        return appointmentRepository

            .findActiveFutureAppointments(

                employeeId,

                LocalDateTime.now(ZONE_ID),

                BLOCKING_STATUSES,

                AppointmentStatus.IN_PROGRESS);
    }

    // ==========================================
    // RANDEVU CAKISMALARINI KONTROL ET
    // ==========================================

    private void checkAppointmentConflicts(

            EmployeeWorkingHoursRequest request,

            List<Appointment> appointments) {

        for (Appointment appointment : appointments) {

            LocalDateTime appointmentStart =

                appointment.getStartDateTime();

            LocalDateTime appointmentEnd =

                appointment.getEndDateTime();

            if (appointmentStart.getDayOfWeek()

                    != request.getDayOfWeek()) {

                continue;
            }

            if (!Boolean.TRUE.equals(

                    request.getWorkingDay())) {

                throw new ConflictException(

                    "APPOINTMENT_SCHEDULE_CONFLICT",

                    "Bu gunde aktif randevu bulunuyor. "

                    + "Calisma gunu kapatilamaz. Randevu ID: "

                    + appointment.getId());
            }

            LocalDateTime newStart =

                appointmentStart.toLocalDate()

                    .atTime(request.getStartTime());

            LocalDateTime newEnd =

                appointmentStart.toLocalDate()

                    .atTime(request.getEndTime());

            if (appointmentStart.isBefore(newStart)

                    || appointmentEnd.isAfter(newEnd)) {

                throw new ConflictException(

                    "APPOINTMENT_SCHEDULE_CONFLICT",

                    "Yeni calisma saatleri mevcut "

                    + "randevu ile cakismaktadir. Randevu ID: "

                    + appointment.getId());
            }
        }
    }

    // ==========================================
    // MESAI DEGISIKLIGINI KONTROL ET
    // ==========================================

    private boolean hasWorkingHoursChanged(

            EmployeeWorkingHours existingHours,

            EmployeeWorkingHoursRequest request) {

        // Yeni kayit her zaman degisiklik sayilir.

        if (existingHours == null) {

            return true;
        }

        boolean workingDay =

            Boolean.TRUE.equals(

                request.getWorkingDay());

        LocalTime requestedStartTime =

            workingDay

                ? request.getStartTime()

                : null;

        LocalTime requestedEndTime =

            workingDay

                ? request.getEndTime()

                : null;

        return existingHours.isWorkingDay() != workingDay

            || !Objects.equals(

                existingHours.getStartTime(),

                requestedStartTime)

            || !Objects.equals(

                existingHours.getEndTime(),

                requestedEndTime);
    }

    // ==========================================
    // SAVE DAY RESULT
    // ==========================================

    private record SaveDayResult(

            EmployeeWorkingHours workingHours,

            boolean changed) {

    }

    // ==========================================
    // BIR GUNU KAYDET VEYA GUNCELLE
    // ==========================================

    private SaveDayResult saveDay(

            Employee employee,

            EmployeeWorkingHoursRequest request) {

        EmployeeWorkingHours existingHours =

            workingHoursRepository

                .findByEmployeeIdAndDayOfWeek(

                    employee.getId(),

                    request.getDayOfWeek())

                .orElse(null);

        // Entity degistirilmeden once kontrol et.

        boolean changed =

            hasWorkingHoursChanged(

                existingHours,

                request);

        EmployeeWorkingHours workingHours =

            existingHours != null

                ? existingHours

                : new EmployeeWorkingHours();

        workingHours.setEmployee(employee);

        workingHours.setDayOfWeek(

            request.getDayOfWeek());

        boolean workingDay =

            Boolean.TRUE.equals(

                request.getWorkingDay());

        workingHours.setWorkingDay(workingDay);

        if (workingDay) {

            workingHours.setStartTime(

                request.getStartTime());

            workingHours.setEndTime(

                request.getEndTime());

        } else {

            workingHours.setStartTime(null);

            workingHours.setEndTime(null);
        }

        EmployeeWorkingHours savedHours =

            workingHoursRepository

                .save(workingHours);

        return new SaveDayResult(

            savedHours,

            changed);
    }

    // ==========================================
    // TEK GUNUN CALISMA SAATINI KAYDET
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeWorkingHoursResponse saveWorkingHours(

            Long employeeId,

            EmployeeWorkingHoursRequest request,

            String email) {

        validateWorkingHours(request);

        User owner = getCurrentOwner(email);

        Employee employee = lockOwnedEmployee(

            employeeId,

            owner.getId());

        List<Appointment> appointments =

            getActiveAppointments(employeeId);

        checkAppointmentConflicts(

            request,

            appointments);

        SaveDayResult result =

            saveDay(employee, request);

        workingHoursRepository.flush();

        // Sadece gercek degisiklik varsa bildir.

        if (result.changed()) {

            employeeNotificationService

                .notifyWorkingHoursUpdated(

                    result.workingHours());
        }

        return new EmployeeWorkingHoursResponse(

            result.workingHours());
    }

    // ==========================================
    // HAFTALIK PROGRAMI KAYDET
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<EmployeeWorkingHoursResponse>

            saveWeeklySchedule(

                Long employeeId,

                List<EmployeeWorkingHoursRequest> requests,

                String email) {

        validateWeeklySchedule(requests);

        User owner = getCurrentOwner(email);

        Employee employee = lockOwnedEmployee(

            employeeId,

            owner.getId());

        List<Appointment> appointments =

            getActiveAppointments(employeeId);

        // Once tum gunleri kontrol et.

        for (EmployeeWorkingHoursRequest request
                : requests) {

            checkAppointmentConflicts(

                request,

                appointments);
        }

        // Kontroller basariliysa kaydet.

        List<EmployeeWorkingHours> savedHours =

            new ArrayList<>();

        boolean scheduleChanged = false;

        for (EmployeeWorkingHoursRequest request
                : requests) {

            SaveDayResult result =

                saveDay(employee, request);

            savedHours.add(

                result.workingHours());

            if (result.changed()) {

                scheduleChanged = true;
            }
        }

        workingHoursRepository.flush();

        // Haftanin kac gunu degisirse degissin
        // sadece bir bildirim olustur.

        if (scheduleChanged) {

            employeeNotificationService

                .notifyWeeklyScheduleUpdated(

                    employee);
        }

        return savedHours.stream()

            .sorted(Comparator.comparing(

                EmployeeWorkingHours::getDayOfWeek))

            .map(EmployeeWorkingHoursResponse::new)

            .toList();
    }

    // ==========================================
    // CALISMA SAATLERINI LISTELE
    // ==========================================

    @Transactional(readOnly = true)
    public List<EmployeeWorkingHoursResponse>

            getWorkingHours(

                Long employeeId,

                String email) {

        User owner = getCurrentOwner(email);

        Employee employee = getOwnedEmployee(

            employeeId,

            owner.getId());

        return workingHoursRepository

            .findByEmployeeId(employee.getId())

            .stream()

            .sorted(Comparator.comparing(

                EmployeeWorkingHours::getDayOfWeek))

            .map(EmployeeWorkingHoursResponse::new)

            .toList();
    }

    // ==========================================
    // BELIRLI BIR GUNU GETIR
    // ==========================================

    @Transactional(readOnly = true)
    public EmployeeWorkingHoursResponse

            getWorkingHoursByDay(

                Long employeeId,

                DayOfWeek dayOfWeek,

                String email) {

        if (dayOfWeek == null) {

            throw new BadRequestException(

                "INVALID_WORKING_HOURS",

                "Haftanin gunu zorunludur");
        }

        User owner = getCurrentOwner(email);

        Employee employee = getOwnedEmployee(

            employeeId,

            owner.getId());

        EmployeeWorkingHours workingHours =

            workingHoursRepository

                .findByEmployeeIdAndDayOfWeek(

                    employee.getId(),

                    dayOfWeek)

                .orElseThrow(() ->

                    new ResourceNotFoundException(

                        "WORKING_HOURS_NOT_FOUND",

                        "Bu gune ait calisma saati bulunamadi"));

        return new EmployeeWorkingHoursResponse(

            workingHours);
    }
}