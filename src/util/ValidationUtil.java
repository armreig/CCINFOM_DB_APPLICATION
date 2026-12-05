package util;

import java.time.LocalDate;
import java.util.regex.Pattern;

public class ValidationUtil {
    
    private static final Pattern AUTHOR_ID_PATTERN = Pattern.compile("^AUT-[0-9]{4}$");
    private static final Pattern BOOK_ID_PATTERN   = Pattern.compile("^BOK-[0-9]{4}$");
    private static final Pattern COPY_ID_PATTERN   = Pattern.compile("^CPY-[0-9]{4}$");
    private static final Pattern MEMBER_ID_PATTERN = Pattern.compile("^MEM-[0-9]{4}$");
    private static final Pattern LOAN_ID_PATTERN   = Pattern.compile("^LON-[0-9]{4}$");
    private static final Pattern FINE_ID_PATTERN   = Pattern.compile("^FIN-[0-9]{4}$");

    private static final Pattern ISBN_13_PATTERN   = Pattern.compile("^97[89]-[0-9]-[0-9]{3}-[0-9]{5}-[0-9]$");
    private static final Pattern EMAIL_PATTERN     = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PH_PHONE_PATTERN  = Pattern.compile("^\\+63-9[0-9]{2}-[0-9]{7}$");

    public static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidAuthorId(String id) {
        return id != null && AUTHOR_ID_PATTERN.matcher(id.trim()).matches();
    }

    public static boolean isValidBookId(String id) {
        return id != null && BOOK_ID_PATTERN.matcher(id.trim()).matches();
    }

    public static boolean isValidCopyId(String id) {
        return id != null && COPY_ID_PATTERN.matcher(id.trim()).matches();
    }

    public static boolean isValidMemberId(String id) {
        return id != null && MEMBER_ID_PATTERN.matcher(id.trim()).matches();
    }

    public static boolean isValidLoanId(String id) {
        return id != null && LOAN_ID_PATTERN.matcher(id.trim()).matches();
    }

    public static boolean isValidFineId(String id) {
        return id != null && FINE_ID_PATTERN.matcher(id.trim()).matches();
    }

    public static boolean isValidIsbn13(String isbn) {
        return isbn != null && ISBN_13_PATTERN.matcher(isbn.trim()).matches();
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhPhone(String phone) {
        return phone != null && PH_PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    public static boolean isValidPublicationYear(int year) {
        int currentYear = LocalDate.now().getYear();
        return year >= 1450 && year <= currentYear + 1;
    }

    public static boolean isValidDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) return false;
        return !endDate.isBefore(startDate);
    }
}