package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

// Sends email through Gmail (needs MAIL_USERNAME and MAIL_PASSWORD).
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    // Plain text email.
    public void sendSimpleEmail(String to, String subject, String text) {
        List<String> recipients = parseRecipients(to);
        if (recipients.isEmpty()) {
            throw new ApiException("At least one recipient email is required.");
        }
        if (!StringUtils.hasText(subject)) {
            throw new ApiException("Subject is required.");
        }
        if (!StringUtils.hasText(text)) {
            throw new ApiException("Message body is required.");
        }

        JavaMailSenderImpl impl = requireConfiguredMailSender();

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(impl.getUsername());
        message.setTo(recipients.toArray(new String[0]));
        message.setSubject(subject);
        message.setText(text);

        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new ApiException("Failed to send email: " + e.getMessage());
        }
    }

    // HTML email with plain text fallback.
    public void sendHtmlEmail(String to, String subject, String htmlBody, String plainTextBody) {
        List<String> recipients = parseRecipients(to);
        if (recipients.isEmpty()) {
            throw new ApiException("At least one recipient email is required.");
        }
        if (!StringUtils.hasText(subject)) {
            throw new ApiException("Subject is required.");
        }
        if (!StringUtils.hasText(htmlBody)) {
            throw new ApiException("HTML message body is required.");
        }
        if (!StringUtils.hasText(plainTextBody)) {
            throw new ApiException("Plain-text fallback body is required.");
        }

        JavaMailSenderImpl impl = requireConfiguredMailSender();

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(impl.getUsername());
            helper.setTo(recipients.toArray(new String[0]));
            helper.setSubject(subject);
            helper.setText(plainTextBody, htmlBody);
            mailSender.send(message);
        } catch (MessagingException | MailException e) {
            throw new ApiException("Failed to send HTML email: " + e.getMessage());
        }
    }

    public void sendEmailWithPdfAttachment(
            String to, String subject, String text, byte[] pdfBytes, String attachmentFileName) {
        List<String> recipients = parseRecipients(to);
        if (recipients.isEmpty()) {
            throw new ApiException("At least one recipient email is required.");
        }
        if (!StringUtils.hasText(subject)) {
            throw new ApiException("Subject is required.");
        }
        if (!StringUtils.hasText(text)) {
            throw new ApiException("Message body is required.");
        }
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new ApiException("PDF attachment is required.");
        }
        if (!StringUtils.hasText(attachmentFileName)) {
            throw new ApiException("Attachment file name is required.");
        }

        JavaMailSenderImpl impl = requireConfiguredMailSender();

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(impl.getUsername());
            helper.setTo(recipients.toArray(new String[0]));
            helper.setSubject(subject);
            helper.setText(text, false);
            helper.addAttachment(attachmentFileName, new ByteArrayResource(pdfBytes), "application/pdf");
            mailSender.send(message);
        } catch (MessagingException | MailException e) {
            throw new ApiException("Failed to send email with PDF: " + e.getMessage());
        }
    }

    private JavaMailSenderImpl requireConfiguredMailSender() {
        if (!(mailSender instanceof JavaMailSenderImpl impl)) {
            throw new ApiException("Mail sender is not configured.");
        }
        if (!StringUtils.hasText(impl.getUsername()) || !StringUtils.hasText(impl.getPassword())) {
            throw new ApiException(
                    "MAIL_USERNAME and MAIL_PASSWORD are not set. Use your Gmail address and a Google App Password (not your normal login password).");
        }
        return impl;
    }

    static List<String> parseRecipients(String to) {
        if (!StringUtils.hasText(to)) {
            return List.of();
        }
        return Arrays.stream(to.split("[,;]"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(s -> s.replace(" ", ""))
                .filter(EmailService::looksLikeEmail)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private static boolean looksLikeEmail(String s) {
        return s.contains("@") && s.indexOf('@') > 0 && s.indexOf('@') < s.length() - 1;
    }
}
