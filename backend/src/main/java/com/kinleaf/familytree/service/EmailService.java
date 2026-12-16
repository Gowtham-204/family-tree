package com.kinleaf.familytree.service;

import com.kinleaf.familytree.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties appProperties;
    private final String mailHost;

    public EmailService(@Autowired(required = false) JavaMailSender mailSender,
                        AppProperties appProperties,
                        @Value("${spring.mail.host:}") String mailHost) {
        this.mailSender = mailSender;
        this.appProperties = appProperties;
        this.mailHost = mailHost;
    }

    public void sendPasswordResetEmail(String recipientEmail, String rawToken) {
        String resetLink = appProperties.getBaseUrl().replaceAll("/+$", "")
                + "/reset-password?token=" + rawToken;

        if (mailSender != null && mailHost != null && !mailHost.isBlank()) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(appProperties.getMailFrom());
                msg.setTo(recipientEmail);
                msg.setSubject("KinLeaf Family Tree - Password Reset");
                msg.setText(
                        "Hello,\n\n" +
                        "We received a request to reset your KinLeaf Family Tree password.\n" +
                        "Open the link below within 30 minutes to choose a new password:\n\n" +
                        resetLink + "\n\n" +
                        "If you did not request this, you can safely ignore this email.\n"
                );
                mailSender.send(msg);
                return;
            } catch (Exception ex) {
                log.error("Failed to send password reset email via SMTP", ex);
            }
        }

        if (appProperties.isLogDevResetLinks()) {
            log.info("[DEV ONLY] Password reset link generated for {}: {}", recipientEmail, resetLink);
        } else {
            log.info("Password reset requested; SMTP host is not configured so email delivery was skipped.");
        }
    }
}
