package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;

import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AppointmentNotificationServiceTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long APPOINTMENT_ID = 100L;

    private static final Long CUSTOMER_ID = 1L;

    private static final Long OWNER_ID = 2L;

    private static final Long EMPLOYEE_USER_ID = 3L;

    private static final String CUSTOMER_NAME =
        "Ali Yilmaz";

    private static final String SHOP_NAME =
        "Elite Premium Barber";

    private static final String SERVICE_NAME =
        "Saç Kesimi";

    private static final LocalDateTime APPOINTMENT_DATE =
        LocalDateTime.of(2026, 12, 10, 14, 30);

    private static final String FORMATTED_DATE =
        "10.12.2026 14:30";

    // ==========================================
    // MOCKS
    // ==========================================

    @Mock
    private NotificationService notificationService;

    @Mock
    private Appointment appointment;

    @Mock
    private BarberShop barberShop;

    @Mock
    private Employee employee;

    @Mock
    private User customer;

    @Mock
    private User owner;

    @Mock
    private User employeeAccount;

    @InjectMocks
    private AppointmentNotificationService
        appointmentNotificationService;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        // Appointment

        when(appointment.getId())
            .thenReturn(APPOINTMENT_ID);

        when(appointment.getCustomer())
            .thenReturn(customer);

        when(appointment.getBarberShop())
            .thenReturn(barberShop);

        when(appointment.getEmployee())
            .thenReturn(employee);

        when(appointment.getServiceName())
            .thenReturn(SERVICE_NAME);

        when(appointment.getStartDateTime())
            .thenReturn(APPOINTMENT_DATE);

        // Customer

        when(customer.getId())
            .thenReturn(CUSTOMER_ID);

        when(customer.getName())
            .thenReturn(CUSTOMER_NAME);

        // Owner

        when(owner.getId())
            .thenReturn(OWNER_ID);

        // Barber shop

        when(barberShop.getName())
            .thenReturn(SHOP_NAME);

        when(barberShop.getOwner())
            .thenReturn(owner);

        // Employee

        when(employee.isActive())
            .thenReturn(true);

        when(employee.getUser())
            .thenReturn(employeeAccount);

        // Employee account

        when(employeeAccount.getId())
            .thenReturn(EMPLOYEE_USER_ID);

        when(employeeAccount.isActive())
            .thenReturn(true);

        when(employeeAccount.getRole())
            .thenReturn("EMPLOYEE");

        // Notification service

        when(notificationService.createNotification(

                anyLong(),

                any(NotificationType.class),

                anyString(),

                anyString(),

                any(NotificationReferenceType.class),

                anyLong()))

            .thenReturn(true);
    }

    // ==========================================
    // HELPER: EXECUTE NOTIFICATION
    // ==========================================

    private void executeNotification(int operation) {

        switch (operation) {

            case 1 -> appointmentNotificationService
                .notifyAppointmentCreated(appointment);

            case 2 -> appointmentNotificationService
                .notifyAppointmentConfirmed(appointment);

            case 3 -> appointmentNotificationService
                .notifyAppointmentRejected(appointment);

            case 4 -> appointmentNotificationService
                .notifyAppointmentCancelledByCustomer(
                    appointment);

            case 5 -> appointmentNotificationService
                .notifyAppointmentCancelledByOwner(
                    appointment);

            case 6 -> appointmentNotificationService
                .notifyAppointmentAutoCancelled(
                    appointment);

            case 7 -> appointmentNotificationService
                .notifyAppointmentStarted(appointment);

            case 8 -> appointmentNotificationService
                .notifyAppointmentCompleted(appointment);

            case 9 -> appointmentNotificationService
                .notifyAppointmentNoShow(appointment);

            case 10 -> appointmentNotificationService
                .notifyAppointmentNoShow(
                    appointment, false);

            case 11 -> appointmentNotificationService
                .notifyAppointmentReminder(appointment);

            default -> throw new IllegalArgumentException(
                "Invalid notification operation");
        }
    }

    // ==========================================
    // HELPER: NOTIFICATION TYPE
    // ==========================================

    private NotificationType getNotificationType(
            int operation) {

        return switch (operation) {

            case 1 ->
                NotificationType.APPOINTMENT_CREATED;

            case 2 ->
                NotificationType.APPOINTMENT_CONFIRMED;

            case 3 ->
                NotificationType.APPOINTMENT_REJECTED;

            case 4 ->
                NotificationType
                    .APPOINTMENT_CANCELLED_BY_CUSTOMER;

            case 5 ->
                NotificationType
                    .APPOINTMENT_CANCELLED_BY_OWNER;

            case 6 ->
                NotificationType
                    .APPOINTMENT_AUTO_CANCELLED;

            case 7 ->
                NotificationType.APPOINTMENT_STARTED;

            case 8 ->
                NotificationType.APPOINTMENT_COMPLETED;

            case 9, 10 ->
                NotificationType.APPOINTMENT_NO_SHOW;

            case 11 ->
                NotificationType.APPOINTMENT_REMINDER;

            default -> throw new IllegalArgumentException(
                "Invalid notification operation");
        };
    }

    // ==========================================
    // HELPER: VERIFY RECIPIENT
    // ==========================================

    private void verifyRecipient(

            Long recipientId,

            NotificationType type,

            boolean expected) {

        verify(

            notificationService,

            times(expected ? 1 : 0))

            .createNotification(

                eq(recipientId),

                eq(type),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(APPOINTMENT_ID));
    }

    // ==========================================
    // HELPER: VERIFY EXACT NOTIFICATION
    // ==========================================

    private void verifyExactNotification(

            Long recipientId,

            NotificationType type,

            String title,

            String message) {

        verify(notificationService, times(1))

            .createNotification(

                recipientId,

                type,

                title,

                message,

                NotificationReferenceType.APPOINTMENT,

                APPOINTMENT_ID);
    }

    // ==========================================
    // HELPER: VERIFY EMPLOYEE NOT NOTIFIED
    // ==========================================

    private void verifyEmployeeNotNotified() {

        verify(notificationService, never())

            .createNotification(

                eq(EMPLOYEE_USER_ID),

                any(NotificationType.class),

                anyString(),

                anyString(),

                any(NotificationReferenceType.class),

                anyLong());
    }

    // ==========================================
    // TEST 1-11: RECIPIENT MATRIX
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "1, false, true, true",

        "2, true, false, true",

        "3, true, false, true",

        "4, false, true, true",

        "5, true, false, true",

        "6, true, true, true",

        "7, true, false, false",

        "8, true, false, false",

        "9, true, false, true",

        "10, true, false, false",

        "11, true, false, true"
    })
    void shouldNotifyCorrectRecipients(

            int operation,

            boolean notifyCustomer,

            boolean notifyOwner,

            boolean notifyEmployee) {

        executeNotification(operation);

        NotificationType type =
            getNotificationType(operation);

        verifyRecipient(

            CUSTOMER_ID,

            type,

            notifyCustomer);

        verifyRecipient(

            OWNER_ID,

            type,

            notifyOwner);

        verifyRecipient(

            EMPLOYEE_USER_ID,

            type,

            notifyEmployee);

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 12: NULL EMPLOYEE
    // ==========================================

    @Test
    void shouldSkipWhenEmployeeIsNull() {

        when(appointment.getEmployee())
            .thenReturn(null);

        appointmentNotificationService
            .notifyAppointmentCreated(appointment);

        verifyRecipient(

            OWNER_ID,

            NotificationType.APPOINTMENT_CREATED,

            true);

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 13: INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldSkipInactiveEmployee() {

        when(employee.isActive())
            .thenReturn(false);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_CONFIRMED,

            true);

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 14: INACTIVE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldSkipInactiveEmployeeAccount() {

        when(employeeAccount.isActive())
            .thenReturn(false);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_CONFIRMED,

            true);

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 15: NULL ACCOUNT ID
    // ==========================================

    @Test
    void shouldSkipEmployeeAccountWithNullId() {

        when(employeeAccount.getId())
            .thenReturn(null);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_CONFIRMED,

            true);

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 16-17: INVALID ACCOUNT ID
    // ==========================================

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void shouldSkipInvalidEmployeeAccountId(
            long userId) {

        when(employeeAccount.getId())
            .thenReturn(userId);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_CONFIRMED,

            true);

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 18: INVALID ROLE
    // ==========================================

    @Test
    void shouldSkipAccountWithInvalidRole() {

        when(employeeAccount.getRole())
            .thenReturn("CUSTOMER");

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_CONFIRMED,

            true);

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 19: NULL ROLE
    // ==========================================

    @Test
    void shouldSkipAccountWithNullRole() {

        when(employeeAccount.getRole())
            .thenReturn(null);

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_CONFIRMED,

            true);

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 20-27: EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 9, 11})
    void shouldPreserveOtherNotificationsWhenEmployeeHasNoAccount(

            int operation) {

        when(employee.getUser())
            .thenReturn(null);

        executeNotification(operation);

        NotificationType type =
            getNotificationType(operation);

        boolean notifyCustomer =

            operation != 1

            && operation != 4;

        boolean notifyOwner =

            operation == 1

            || operation == 4

            || operation == 6;

        verifyRecipient(

            CUSTOMER_ID,

            type,

            notifyCustomer);

        verifyRecipient(

            OWNER_ID,

            type,

            notifyOwner);

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 28-31: REMINDER RETURN VALUES
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "true, true, true",

        "true, false, true",

        "false, true, true",

        "false, false, false"
    })
    void shouldReturnCorrectReminderResult(

            boolean customerCreated,

            boolean employeeCreated,

            boolean expectedResult) {

        when(notificationService.createNotification(

                eq(CUSTOMER_ID),

                eq(NotificationType.APPOINTMENT_REMINDER),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(APPOINTMENT_ID)))

            .thenReturn(customerCreated);

        when(notificationService.createNotification(

                eq(EMPLOYEE_USER_ID),

                eq(NotificationType.APPOINTMENT_REMINDER),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(APPOINTMENT_ID)))

            .thenReturn(employeeCreated);

        boolean result =

            appointmentNotificationService
                .notifyAppointmentReminder(appointment);

        assertEquals(expectedResult, result);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_REMINDER,

            true);

        verifyRecipient(

            EMPLOYEE_USER_ID,

            NotificationType.APPOINTMENT_REMINDER,

            true);

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 32-33: REMINDER WITHOUT EMPLOYEE ACCOUNT
    // ==========================================

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldReturnCustomerReminderResultWhenEmployeeHasNoAccount(

            boolean customerCreated) {

        when(employee.getUser())
            .thenReturn(null);

        when(notificationService.createNotification(

                eq(CUSTOMER_ID),

                eq(NotificationType.APPOINTMENT_REMINDER),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(APPOINTMENT_ID)))

            .thenReturn(customerCreated);

        boolean result =

            appointmentNotificationService
                .notifyAppointmentReminder(appointment);

        assertEquals(customerCreated, result);

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_REMINDER,

            true);

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 34-36: LEGACY SHOP WITHOUT OWNER
    // ==========================================

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 6})
    void shouldSkipMissingOwnerAndPreserveOtherRecipients(

            int operation) {

        when(barberShop.getOwner())
            .thenReturn(null);

        executeNotification(operation);

        NotificationType type =
            getNotificationType(operation);

        verifyRecipient(

            CUSTOMER_ID,

            type,

            operation == 6);

        verifyRecipient(

            OWNER_ID,

            type,

            false);

        verifyRecipient(

            EMPLOYEE_USER_ID,

            type,

            true);

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 37: CREATED EMPLOYEE MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeAppointmentMessage() {

        appointmentNotificationService
            .notifyAppointmentCreated(appointment);

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType.APPOINTMENT_CREATED,

            "Yeni randevu talebi",

            FORMATTED_DATE

                + " tarihinde "

                + SERVICE_NAME

                + " hizmeti için size yeni bir "

                + "randevu oluşturuldu.");
    }

    // ==========================================
    // TEST 38: CONFIRMED EMPLOYEE MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeConfirmedMessage() {

        appointmentNotificationService
            .notifyAppointmentConfirmed(appointment);

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType.APPOINTMENT_CONFIRMED,

            "Randevunuz onaylandı",

            FORMATTED_DATE

                + " tarihli "

                + SERVICE_NAME

                + " randevunuz onaylandı.");
    }

    // ==========================================
    // TEST 39: REJECTED EMPLOYEE MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeRejectedMessage() {

        appointmentNotificationService
            .notifyAppointmentRejected(appointment);

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType.APPOINTMENT_REJECTED,

            "Randevu talebi reddedildi",

            FORMATTED_DATE

                + " tarihli "

                + SERVICE_NAME

                + " randevu talebi reddedildi.");
    }

    // ==========================================
    // TEST 40: CUSTOMER CANCELLED MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeCustomerCancelledMessage() {

        appointmentNotificationService
            .notifyAppointmentCancelledByCustomer(
                appointment);

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType
                .APPOINTMENT_CANCELLED_BY_CUSTOMER,

            "Randevu müşteri tarafından iptal edildi",

            FORMATTED_DATE

                + " tarihli "

                + SERVICE_NAME

                + " randevunuz müşteri tarafından "

                + "iptal edildi.");
    }

    // ==========================================
    // TEST 41: OWNER CANCELLED MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeOwnerCancelledMessage() {

        appointmentNotificationService
            .notifyAppointmentCancelledByOwner(
                appointment);

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType
                .APPOINTMENT_CANCELLED_BY_OWNER,

            "Randevu işletme tarafından iptal edildi",

            FORMATTED_DATE

                + " tarihli "

                + SERVICE_NAME

                + " randevunuz işletme sahibi tarafından "

                + "iptal edildi.");
    }

    // ==========================================
    // TEST 42: AUTO CANCELLED MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeAutoCancelledMessage() {

        appointmentNotificationService
            .notifyAppointmentAutoCancelled(
                appointment);

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType.APPOINTMENT_AUTO_CANCELLED,

            "Randevu otomatik iptal edildi",

            FORMATTED_DATE

                + " tarihli "

                + SERVICE_NAME

                + " randevunuz zamanında onaylanmadığı "

                + "için sistem tarafından iptal edildi.");
    }

    // ==========================================
    // TEST 43: NO SHOW MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeNoShowMessage() {

        appointmentNotificationService
            .notifyAppointmentNoShow(appointment, true);

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType.APPOINTMENT_NO_SHOW,

            "Müşteri randevuya gelmedi",

            FORMATTED_DATE

                + " tarihli "

                + SERVICE_NAME

                + " randevunuz, müşterinin "

                + "randevuya katılmaması nedeniyle "

                + "NO_SHOW olarak işaretlendi.");

        verifyRecipient(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_NO_SHOW,

            true);

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 44: EMPLOYEE REMINDER MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectEmployeeReminderMessage() {

        assertTrue(

            appointmentNotificationService
                .notifyAppointmentReminder(appointment));

        verifyExactNotification(

            EMPLOYEE_USER_ID,

            NotificationType.APPOINTMENT_REMINDER,

            "Yaklaşan randevunuz var",

            FORMATTED_DATE

                + " tarihli "

                + SERVICE_NAME

                + " randevunuz yaklaşıyor. "

                + "Hazırlıklarınızı tamamlayabilirsiniz.");
    }

    // ==========================================
    // TEST 45: CUSTOMER STARTED MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectCustomerStartedMessage() {

        appointmentNotificationService
            .notifyAppointmentStarted(appointment);

        verifyExactNotification(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_STARTED,

            "Randevunuz başladı",

            SHOP_NAME

                + " işletmesindeki "

                + SERVICE_NAME

                + " randevunuz başladı.");

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 46: CUSTOMER COMPLETED MESSAGE
    // ==========================================

    @Test
    void shouldCreateCorrectCustomerCompletedMessage() {

        appointmentNotificationService
            .notifyAppointmentCompleted(appointment);

        verifyExactNotification(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_COMPLETED,

            "Randevunuz tamamlandı",

            SHOP_NAME

                + " işletmesindeki "

                + SERVICE_NAME

                + " randevunuz başarıyla tamamlandı."

                + " Bizi tercih ettiğiniz için teşekkür ederiz.");

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 47: CUSTOMER NO SHOW MESSAGE
    // ==========================================

    @Test
    void shouldNotifyOnlyCustomerWhenEmployeeMarksNoShow() {

        appointmentNotificationService
            .notifyAppointmentNoShow(appointment, false);

        verifyExactNotification(

            CUSTOMER_ID,

            NotificationType.APPOINTMENT_NO_SHOW,

            "Randevu durumunuz güncellendi",

            SHOP_NAME

                + " işletmesindeki "

                + FORMATTED_DATE

                + " tarihli randevunuz, randevuya "

                + "katılmadığınız şeklinde işaretlendi.");

        verifyEmployeeNotNotified();

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 48-50: EXCEPTION PROPAGATION
    // ==========================================

    @ParameterizedTest
    @ValueSource(ints = {1, 6, 11})
    void shouldPropagateEmployeeNotificationException(

            int operation) {

        NotificationType type =
            getNotificationType(operation);

        RuntimeException expectedException =

            new RuntimeException(
                "Notification database error");

        when(notificationService.createNotification(

                eq(EMPLOYEE_USER_ID),

                eq(type),

                anyString(),

                anyString(),

                eq(NotificationReferenceType.APPOINTMENT),

                eq(APPOINTMENT_ID)))

            .thenThrow(expectedException);

        RuntimeException actualException =

            assertThrows(

                RuntimeException.class,

                () -> executeNotification(operation));

        assertSame(

            expectedException,

            actualException);

        verifyRecipient(

            EMPLOYEE_USER_ID,

            type,

            true);

        verifyRecipient(

            CUSTOMER_ID,

            type,

            operation == 6 || operation == 11);

        verifyRecipient(

            OWNER_ID,

            type,

            operation == 1 || operation == 6);

        verifyNoMoreInteractions(notificationService);
    }
}