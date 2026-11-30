package com.berberapp.service;

import java.util.List;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.BarberApplication;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.UserRepository;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class BarberApplicationNotificationService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final NotificationService notificationService;

    private final UserRepository userRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberApplicationNotificationService(

            NotificationService notificationService,

            UserRepository userRepository) {

        this.notificationService =
                notificationService;

        this.userRepository =
                userRepository;
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String getApplicantName(
            BarberApplication application) {

        return application.getUser().getName();
    }

    private String getShopName(
            BarberApplication application) {

        return application.getShopName();
    }

    // ==========================================
    // NOTIFY APPLICANT
    // ==========================================

    private void notifyApplicant(

            BarberApplication application,

            NotificationType type,

            String title,

            String message) {

        notificationService.createNotification(

                application.getUser().getId(),

                type,

                title,

                message,

                NotificationReferenceType.BARBER_APPLICATION,

                application.getId());
    }

    // ==========================================
    // NOTIFY ADMINS
    // ==========================================

    private void notifyAdmins(

            BarberApplication application,

            NotificationType type,

            String title,

            String message) {

        List<User> admins =
                userRepository.findByRole("ADMIN");

        for (User admin : admins) {

            notificationService.createNotification(

                    admin.getId(),

                    type,

                    title,

                    message,

                    NotificationReferenceType.BARBER_APPLICATION,

                    application.getId());
        }
    }

    // ==========================================
    // APPLICATION CREATED
    // ==========================================

    public void notifyApplicationCreated(
            BarberApplication application) {

        String title =
                "Yeni işletme başvurusu";

        String message =
                getApplicantName(application)

                + " isimli kullanıcı, "

                + getShopName(application)

                + " adlı işletme için başvuru oluşturdu."

                + " Başvuruyu yönetim panelinden "

                + "inceleyebilirsiniz.";

        notifyAdmins(

                application,

                NotificationType.BARBER_APPLICATION_CREATED,

                title,

                message);
    }

    // ==========================================
    // APPLICATION APPROVED
    // ==========================================

    public void notifyApplicationApproved(
            BarberApplication application) {

        String title =
                "İşletme başvurunuz onaylandı";

        String message =
                getShopName(application)

                + " adlı işletmeniz için yaptığınız "

                + "başvuru onaylandı."

                + " Artık işletme yönetim panelini "

                + "kullanabilirsiniz.";

        notifyApplicant(

                application,

                NotificationType.BARBER_APPLICATION_APPROVED,

                title,

                message);
    }

    // ==========================================
    // APPLICATION REJECTED
    // ==========================================

    public void notifyApplicationRejected(
            BarberApplication application) {

        String title =
                "İşletme başvurunuz reddedildi";

        String message =
                getShopName(application)

                + " adlı işletmeniz için yaptığınız "

                + "başvuru reddedildi."

                + " Reddedilme nedenini başvuru "

                + "detaylarından inceleyebilirsiniz.";

        notifyApplicant(

                application,

                NotificationType.BARBER_APPLICATION_REJECTED,

                title,

                message);
    }
}