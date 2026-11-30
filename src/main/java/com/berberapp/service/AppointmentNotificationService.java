package com.berberapp.service;

import com.berberapp.entity.Employee;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class AppointmentNotificationService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final NotificationService notificationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentNotificationService(
            NotificationService notificationService) {

        this.notificationService =
                notificationService;
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String getAppointmentDate(
            Appointment appointment) {

        return appointment.getStartDateTime()
                .format(DATE_FORMATTER);
    }

    private String getShopName(
            Appointment appointment) {

        return appointment.getBarberShop()
                .getName();
    }

    private String getCustomerName(
            Appointment appointment) {

        return appointment.getCustomer()
                .getName();
    }

    private String getServiceName(
            Appointment appointment) {

        return appointment.getServiceName();
    }

    // ==========================================
    // NOTIFY CUSTOMER
    // ==========================================

    private void notifyCustomer(

            Appointment appointment,

            NotificationType type,

            String title,

            String message) {

        notificationService.createNotification(

                appointment.getCustomer().getId(),

                type,

                title,

                message,

                NotificationReferenceType.APPOINTMENT,

                appointment.getId());
    }

    // ==========================================
    // NOTIFY OWNER
    // ==========================================

    private void notifyOwner(

            Appointment appointment,

            NotificationType type,

            String title,

            String message) {

        User owner =
                appointment.getBarberShop()
                        .getOwner();

        // Legacy barber shops may not have an owner.

        if (owner == null) {

            return;
        }

        notificationService.createNotification(

                owner.getId(),

                type,

                title,

                message,

                NotificationReferenceType.APPOINTMENT,

                appointment.getId());
    }

    // ==========================================
    // APPOINTMENT CREATED
    // ==========================================

    public void notifyAppointmentCreated(
            Appointment appointment) {

        String title =
                "Yeni randevu talebi";

        String message =
                getCustomerName(appointment)

                + " isimli müşteri, "

                + getAppointmentDate(appointment)

                + " tarihinde "

                + getServiceName(appointment)

                + " hizmeti için randevu oluşturdu.";

        notifyOwner(

                appointment,

                NotificationType.APPOINTMENT_CREATED,

                title,

                message);
        notifyEmployee(

                appointment,

                NotificationType.APPOINTMENT_CREATED,

                "Yeni randevu talebi",

                getAppointmentDate(appointment)
                    + " tarihinde "
                    + getServiceName(appointment)
                    + " hizmeti için size yeni bir "
                    + "randevu oluşturuldu.");
    }

    // ==========================================
    // APPOINTMENT CONFIRMED
    // ==========================================

    public void notifyAppointmentConfirmed(
            Appointment appointment) {

        String title =
                "Randevunuz onaylandı";

        String message =
                getShopName(appointment)

                + " işletmesindeki "

                + getAppointmentDate(appointment)

                + " tarihli "

                + getServiceName(appointment)

                + " randevunuz onaylandı.";

        notifyCustomer(

                appointment,

                NotificationType.APPOINTMENT_CONFIRMED,

                title,

                message);
        notifyEmployee(

                appointment,

                NotificationType.APPOINTMENT_CONFIRMED,

                "Randevunuz onaylandı",

                getAppointmentDate(appointment)
                    + " tarihli "
                    + getServiceName(appointment)
                    + " randevunuz onaylandı.");
    }

    // ==========================================
    // APPOINTMENT REJECTED
    // ==========================================

    public void notifyAppointmentRejected(
            Appointment appointment) {

        String title =
                "Randevu talebiniz reddedildi";

        String message =
                getShopName(appointment)

                + " işletmesindeki "

                + getAppointmentDate(appointment)

                + " tarihli randevu talebiniz reddedildi."

                + " Detayları randevu ekranından "
                + "inceleyebilirsiniz.";

        notifyCustomer(

                appointment,

                NotificationType.APPOINTMENT_REJECTED,

                title,

                message);
        notifyEmployee(

                appointment,

                NotificationType.APPOINTMENT_REJECTED,

                "Randevu talebi reddedildi",

                getAppointmentDate(appointment)
                    + " tarihli "
                    + getServiceName(appointment)
                    + " randevu talebi reddedildi.");
    }

    // ==========================================
    // CANCELLED BY CUSTOMER
    // ==========================================

    public void notifyAppointmentCancelledByCustomer(
            Appointment appointment) {

        String title =
                "Müşteri randevuyu iptal etti";

        String message =
                getCustomerName(appointment)

                + " isimli müşteri, "

                + getAppointmentDate(appointment)

                + " tarihli "

                + getServiceName(appointment)

                + " randevusunu iptal etti.";

        notifyOwner(

                appointment,

                NotificationType.APPOINTMENT_CANCELLED_BY_CUSTOMER,

                title,

                message);
        notifyEmployee(

                appointment,

                NotificationType.APPOINTMENT_CANCELLED_BY_CUSTOMER,

                "Randevu müşteri tarafından iptal edildi",

                getAppointmentDate(appointment)
                    + " tarihli "
                    + getServiceName(appointment)
                    + " randevunuz müşteri tarafından "
                    + "iptal edildi.");
    }

    // ==========================================
    // CANCELLED BY OWNER
    // ==========================================

    public void notifyAppointmentCancelledByOwner(
            Appointment appointment) {

        String title =
                "Randevunuz iptal edildi";

        String message =
                getShopName(appointment)

                + " işletmesindeki "

                + getAppointmentDate(appointment)

                + " tarihli randevunuz işletme tarafından "

                + "iptal edildi. Detayları randevu "

                + "ekranından inceleyebilirsiniz.";

        notifyCustomer(

                appointment,

                NotificationType.APPOINTMENT_CANCELLED_BY_OWNER,

                title,

                message);
        notifyEmployee(

                appointment,

                NotificationType.APPOINTMENT_CANCELLED_BY_OWNER,

                "Randevu işletme tarafından iptal edildi",

                getAppointmentDate(appointment)
                    + " tarihli "
                    + getServiceName(appointment)
                    + " randevunuz işletme sahibi tarafından "
                    + "iptal edildi.");
    }

    // ==========================================
    // APPOINTMENT STARTED
    // ==========================================

    public void notifyAppointmentStarted(
            Appointment appointment) {

        String title =
                "Randevunuz başladı";

        String message =
                getShopName(appointment)

                + " işletmesindeki "

                + getServiceName(appointment)

                + " randevunuz başladı.";

        notifyCustomer(

                appointment,

                NotificationType.APPOINTMENT_STARTED,

                title,

                message);
    }

    // ==========================================
    // APPOINTMENT COMPLETED
    // ==========================================

    public void notifyAppointmentCompleted(
            Appointment appointment) {

        String title =
                "Randevunuz tamamlandı";

        String message =
                getShopName(appointment)

                + " işletmesindeki "

                + getServiceName(appointment)

                + " randevunuz başarıyla tamamlandı."

                + " Bizi tercih ettiğiniz için teşekkür ederiz.";

        notifyCustomer(

                appointment,

                NotificationType.APPOINTMENT_COMPLETED,

                title,

                message);
    }

 // ==========================================
 // APPOINTMENT NO SHOW
 // ==========================================

 public void notifyAppointmentNoShow(
         Appointment appointment) {

     notifyAppointmentNoShow(appointment, true);
 }

 // ==========================================
 // APPOINTMENT NO SHOW - RECIPIENT CONTROL
 // ==========================================

 public void notifyAppointmentNoShow(

         Appointment appointment,
         boolean notifyAssignedEmployee) {

     String title =
             "Randevu durumunuz güncellendi";

     String message =
             getShopName(appointment)
             + " işletmesindeki "
             + getAppointmentDate(appointment)
             + " tarihli randevunuz, randevuya "
             + "katılmadığınız şeklinde işaretlendi.";

     // Musteriye her durumda bildirim gonder.

     notifyCustomer(

             appointment,

             NotificationType.APPOINTMENT_NO_SHOW,

             title,

             message);

     // Islemi calisan yapmadiysa calisana da bildir.

     if (notifyAssignedEmployee) {

         notifyEmployee(

                 appointment,

                 NotificationType.APPOINTMENT_NO_SHOW,

                 "Müşteri randevuya gelmedi",

                 getAppointmentDate(appointment)
                     + " tarihli "
                     + getServiceName(appointment)
                     + " randevunuz, müşterinin "
                     + "randevuya katılmaması nedeniyle "
                     + "NO_SHOW olarak işaretlendi.");
     }
 }
    
 // ==========================================
 // APPOINTMENT AUTO CANCELLED
 // ==========================================

 public void notifyAppointmentAutoCancelled(
         Appointment appointment) {

     String customerTitle =
             "Randevunuz otomatik iptal edildi";

     String customerMessage =
             getShopName(appointment)

             + " işletmesindeki "

             + getAppointmentDate(appointment)

             + " tarihli randevunuz, işletme tarafından "

             + "zamanında onaylanmadığı için sistem "

             + "tarafından otomatik olarak iptal edildi.";

     notifyCustomer(

             appointment,

             NotificationType.APPOINTMENT_AUTO_CANCELLED,

             customerTitle,

             customerMessage);

     String ownerTitle =
             "Onaylanmayan randevu iptal edildi";

     String ownerMessage =
             getCustomerName(appointment)

             + " isimli müşterinin "

             + getAppointmentDate(appointment)

             + " tarihli randevusu, zamanında "

             + "onaylanmadığı için sistem tarafından "

             + "otomatik olarak iptal edildi.";

     notifyOwner(

             appointment,

             NotificationType.APPOINTMENT_AUTO_CANCELLED,

             ownerTitle,

             ownerMessage);
     notifyEmployee(

    	        appointment,

    	        NotificationType.APPOINTMENT_AUTO_CANCELLED,

    	        "Randevu otomatik iptal edildi",

    	        getAppointmentDate(appointment)
    	            + " tarihli "
    	            + getServiceName(appointment)
    	            + " randevunuz zamanında onaylanmadığı "
    	            + "için sistem tarafından iptal edildi.");
 }
 
//==========================================
//APPOINTMENT REMINDER
//==========================================

 public boolean notifyAppointmentReminder(
	        Appointment appointment) {

	    String title =
	            "Randevunuzu unutmayın!";

	    String message =
	            getShopName(appointment)
	            + " işletmesindeki "
	            + getAppointmentDate(appointment)
	            + " tarihli "
	            + getServiceName(appointment)
	            + " randevunuz yaklaşıyor.";

	    boolean customerNotificationCreated =
	            notificationService.createNotification(

	                    appointment.getCustomer().getId(),

	                    NotificationType.APPOINTMENT_REMINDER,

	                    title,

	                    message,

	                    NotificationReferenceType.APPOINTMENT,

	                    appointment.getId());

	    boolean employeeNotificationCreated =
	            notifyEmployee(

	                    appointment,

	                    NotificationType.APPOINTMENT_REMINDER,

	                    "Yaklaşan randevunuz var",

	                    getAppointmentDate(appointment)
	                        + " tarihli "
	                        + getServiceName(appointment)
	                        + " randevunuz yaklaşıyor. "
	                        + "Hazırlıklarınızı tamamlayabilirsiniz.");

	    return customerNotificationCreated
	            || employeeNotificationCreated;
	}
//==========================================
//NOTIFY EMPLOYEE
//==========================================

private boolean notifyEmployee(

      Appointment appointment,
      NotificationType type,
      String title,
      String message) {

  Employee employee = appointment.getEmployee();

  if (employee == null || !employee.isActive()) {
      return false;
  }

  User user = employee.getUser();

  if (user == null
          || user.getId() == null
          || user.getId() <= 0
          || !user.isActive()
          || !"EMPLOYEE".equals(user.getRole())) {

      return false;
  }

  return notificationService.createNotification(

          user.getId(),
          type,
          title,
          message,
          NotificationReferenceType.APPOINTMENT,
          appointment.getId());
}
}