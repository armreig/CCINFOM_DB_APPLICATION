package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class SecurityUtil {

    public static String hashSHA256(String plainText) {
        if (plainText == null) return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedHash.length);
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available in this JVM.", e);
        }
    }

    public static boolean verifyPassword(String enteredPassword, String storedHash) {
        if (enteredPassword == null || storedHash == null) return false;
        return hashSHA256(enteredPassword).equalsIgnoreCase(storedHash.trim());
    }

    public static String maskEmail(String email, String viewerRole) {
        if ("ADMIN".equalsIgnoreCase(viewerRole) || email == null || !email.contains("@")) {
            return email;
        }
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) return "***" + email.substring(atIndex);
        return email.charAt(0) + "***" + email.substring(atIndex);
    }

    public static String maskPhone(String phone, String viewerRole) {
        if ("ADMIN".equalsIgnoreCase(viewerRole) || phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, phone.length() - 7) + "****" + phone.substring(phone.length() - 3);
    }
}