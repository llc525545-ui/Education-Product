package ru.up.pustobaev.service;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.security.SecureRandom;

public class EmailService {

    // ── генератор кода подтверждения (криптостойкий) ──
    private static final SecureRandom RANDOM = new SecureRandom();

    public static String generateCode() {
        int code = RANDOM.nextInt(900_000) + 100_000; // 6 цифр: 100000–999999
        return String.valueOf(code);
    }

    // ── отправка кода на почту ──
    public static void sendConfirmationCode(String toEmail, String code) throws MessagingException {
        String from = AppConfig.get("mail.from");
        String appPassword = AppConfig.get("mail.app-password");

        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(from, appPassword);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(from));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject("Код подтверждения");
        message.setText("Ваш код подтверждения: " + code);

        Transport.send(message);
    }
}