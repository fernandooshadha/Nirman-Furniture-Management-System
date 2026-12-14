package lk.ijse.nirman.services;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

public class EmailService {

    private static final String ADMIN_EMAIL = "oshadhafdo89@gmail.com";

    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";

    /**
     * Sends a password recovery verification code
     * to the main administrator email.
     */
    public void sendVerificationCode(String username, String code)
            throws MessagingException {

        String senderEmail = System.getenv("oshadhafdo89@gmail.com");
        String appPassword = System.getenv("qalnmfnpnpzfdfmg");

        if (senderEmail == null || senderEmail.isBlank()
                || appPassword == null || appPassword.isBlank()) {
            throw new IllegalStateException(
                    "Gmail credentials are not configured. " +
                    "Set NIRMAN_GMAIL_ADDRESS and NIRMAN_GMAIL_APP_PASSWORD."
            );
        }

        Properties properties = new Properties();

        properties.put("mail.smtp.host", SMTP_HOST);
        properties.put("mail.smtp.port", SMTP_PORT);
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "10000");
        properties.put("mail.smtp.writetimeout", "10000");

        Session session = Session.getInstance(
                properties,
                new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(
                                senderEmail,
                                appPassword.replaceAll("\\s+", "")
                        );
                    }
                }
        );

        Message message = new MimeMessage(session);

        message.setFrom(new InternetAddress(senderEmail));

        message.setRecipient(
                Message.RecipientType.TO,
                new InternetAddress(ADMIN_EMAIL)
        );

        message.setSubject("Nirman Furniture - Password Recovery Code");

        String emailBody =
                "Hello Administrator,\n\n"
                + "A password recovery request was made for the account: "
                + username + "\n\n"
                + "Your verification code is:\n\n"
                + code + "\n\n"
                + "This code will expire in 5 minutes.\n"
                + "Please do not share this code with anyone.\n\n"
                + "If you did not request this code, you can ignore this email.\n\n"
                + "Regards,\n"
                + "Nirman Furniture Management System";

        message.setText(emailBody);

        Transport.send(message);
    }
}
