package com.eventsphere.util;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;

/**
 * Outgoing mail helper.
 *
 * Configure SMTP via environment variables:
 *   EVENTSPHERE_SMTP_HOST, EVENTSPHERE_SMTP_PORT (default 587),
 *   EVENTSPHERE_SMTP_USER, EVENTSPHERE_SMTP_PASSWORD,
 *   EVENTSPHERE_SMTP_FROM, EVENTSPHERE_SMTP_TLS (true/false, default true)
 *
 * This deployment ships WITHOUT a mail library/server: when no SMTP host
 * is configured, messages are logged and surfaced in-app (notifications)
 * instead of emailed, and send() returns false. Add a Jakarta Mail
 * implementation and complete sendViaSmtp() to enable real delivery.
 */
// EventSphere project (TYBCA) - helper for sending emails.
// Email sending needs SMTP server settings (host, user, password),
// which are read from environment variables. If no SMTP host is
// configured, send() returns false and the caller falls back to
// saving the message in-app (notifications table + server log).
public final class MailUtil {

    private MailUtil() {
    }

    public static boolean isConfigured() {
        String host = System.getenv("EVENTSPHERE_SMTP_HOST");
        return host != null && !host.isBlank();
    }

    public static boolean send(String to, String subject, String body) {
        if (!isConfigured()) {
            return false;
        }
        return sendViaSmtp(to, subject, body);
    }

    private static boolean sendViaSmtp(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            return false;
        }
        String host = System.getenv("EVENTSPHERE_SMTP_HOST");
        String port = envOrDefault("EVENTSPHERE_SMTP_PORT", "587");
        String user = System.getenv("EVENTSPHERE_SMTP_USER");
        String password = System.getenv("EVENTSPHERE_SMTP_PASSWORD");
        String from = envOrDefault("EVENTSPHERE_SMTP_FROM", user);
        boolean tls = !"false".equalsIgnoreCase(envOrDefault("EVENTSPHERE_SMTP_TLS", "true"));

        if (from == null || from.isBlank()) {
            return false;
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", host.trim());
        props.put("mail.smtp.port", port.trim());
        props.put("mail.smtp.starttls.enable", String.valueOf(tls));
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");
        props.put("mail.smtp.writetimeout", "5000");

        boolean hasAuth = user != null && !user.isBlank() && password != null && !password.isBlank();
        props.put("mail.smtp.auth", String.valueOf(hasAuth));

        final Session session;
        if (user != null && !user.isBlank() && password != null && !password.isBlank()) {
            final String smtpUser = user.trim();
            final String smtpPassword = password;
            session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(smtpUser, smtpPassword);
                }
            });
        } else {
            session = Session.getInstance(props);
        }

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from.trim()));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to.trim(), false));
            message.setSubject(subject == null ? "" : subject, "UTF-8");
            message.setText(body == null ? "" : body, "UTF-8");
            Transport.send(message);
            return true;
        } catch (MessagingException e) {
            return false;
        }
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
