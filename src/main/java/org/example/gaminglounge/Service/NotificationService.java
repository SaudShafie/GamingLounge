package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Notification;
import org.example.gaminglounge.Repository.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final WhatsAppService whatsAppService;
    private final EmailService emailService;
    private final NotificationRepository notificationRepository;

    public Notification findNotificationById(Integer id) {
        Notification notification = notificationRepository.findNotificationById(id);
        if (notification == null) {
            throw new ApiException("Notification not found");
        }
        return notification;
    }
    public boolean sendWhatsAppMessage(String n, String message) {
        whatsAppService.sendWhatsAppMessage(n, message);
        return true;
    }

    public boolean sendEmail(String to, String subject, String body) {
        emailService.sendSimpleEmail(to, subject, body);
        return true;
    }
}
