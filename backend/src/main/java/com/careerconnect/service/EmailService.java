package com.careerconnect.service;

import com.careerconnect.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final AppProperties appProperties;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public EmailService(AppProperties appProperties, ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.appProperties = appProperties;
        this.mailSenderProvider = mailSenderProvider;
    }

    @Async("taskExecutor")
    public void sendEmail(String to, String subject, String body) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (!appProperties.getMail().isEnabled() || sender == null) {
            log.info("[MAIL-LOG-MODE] to={} | subject='{}' | body={}", to, subject, body);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(appProperties.getMail().getFrom());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
            log.info("Email sent successfully to {} with subject '{}'", to, subject);
        } catch (Exception ex) {
            log.error("Failed to send email to {}: {}", to, ex.getMessage());
        }
    }

    public void sendVerificationEmail(String to, String fullName, String rawToken) {
        String link = appProperties.getFrontendUrl() + "/verify-email?token=" + rawToken;
        String body = """
                Hi %s,

                Welcome to CareerConnect! Please verify your email address using the link below:
                %s

                This link expires in 24 hours.

                — CareerConnect Team
                """.formatted(fullName, link);
        sendEmail(to, "Verify your CareerConnect account", body);
    }

    public void sendPasswordResetEmail(String to, String fullName, String rawToken) {
        String link = appProperties.getFrontendUrl() + "/reset-password?token=" + rawToken;
        String body = """
                Hi %s,

                We received a request to reset your CareerConnect password. Use the link below to set a new password:
                %s

                This link expires in 1 hour. If you did not request this, you can safely ignore this email.

                — CareerConnect Team
                """.formatted(fullName, link);
        sendEmail(to, "Reset your CareerConnect password", body);
    }
}
