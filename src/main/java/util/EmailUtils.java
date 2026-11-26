package util;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.InputStream;
import java.util.Properties;
import java.util.Random;

public class EmailUtils {

    private static String getConfig(String name) {
        String env = System.getenv(name);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        try (InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream("config.properties")) {
            if (input != null) {
                Properties prop = new Properties();
                prop.load(input);
                String value = prop.getProperty(name);
                if (value != null && !value.isBlank()) {
                    return value.trim();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    public static String generateOTP() {
        Random rnd = new Random();
        int number = 100000 + rnd.nextInt(900000);
        return String.valueOf(number);
    }

    public static boolean sendOTPEmail(String toEmail, String otpCode, String purpose) {
        // In ra Console của Tomcat để đối chiếu khi test
        System.out.println("==================================================");
        System.out.println("[KEEBHUB OTP - " + purpose + "] Gửi tới: " + toEmail);
        System.out.println(">>> MÃ XÁC THỰC 6 SỐ CỦA BẠN LÀ: " + otpCode + " <<<");
        System.out.println("==================================================");

        final String senderEmail = getConfig("MAIL_USER");
        // Tự động xóa khoảng trắng nếu copy App Password dạng "abcd efgh ijkl mnop"
        final String appPassword = getConfig("MAIL_APP_PASSWORD").replaceAll("\\s+", "");

        if (senderEmail.isBlank() || appPassword.isBlank()) {
            System.out.println("[CẢNH BÁO] Chưa khai báo MAIL_USER / MAIL_APP_PASSWORD trong config.properties "
                    + "nên hệ thống chưa gửi qua Gmail. Dùng mã OTP in ở trên để test.");
            return false;
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(senderEmail, appPassword);
            }
        });

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(senderEmail, "KeebHub Marketplace", "UTF-8"));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail.trim()));
            message.setSubject("[KeebHub] Mã xác thực OTP: " + otpCode, "UTF-8");

            String htmlContent = "<div style='font-family:Arial,sans-serif;max-width:480px;margin:0 auto;padding:24px;border:1px solid #E2E8F0;border-radius:12px;'>"
                    + "<h2 style='color:#1B64F2;margin-top:0;'>KeebHub</h2>"
                    + "<p>Xin chào,</p>"
                    + "<p>Mã xác thực OTP cho yêu cầu <strong>" + purpose + "</strong> của bạn là:</p>"
                    + "<div style='font-size:28px;font-weight:bold;letter-spacing:6px;color:#0F172A;background:#F1F5F9;padding:14px;text-align:center;border-radius:8px;margin:20px 0;'>"
                    + otpCode + "</div>"
                    + "<p style='color:#64748B;font-size:13px;'>Mã này có hiệu lực trong vòng 05 phút. Tuyệt đối không chia sẻ mã này cho người khác.</p>"
                    + "</div>";

            message.setContent(htmlContent, "text/html; charset=UTF-8");
            Transport.send(message);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return email;
        String[] parts = email.split("@");
        String name = parts[0];
        if (name.length() <= 3) return name + "••••@" + parts[1];
        return name.substring(0, 3) + "••••••@" + parts[1];
    }
}