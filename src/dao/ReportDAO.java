package dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;
import util.SecurityUtil;

public class ReportDAO {

    public List<Object[]> getMemberStandingReport(String deptFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT m.member_id, m.school_id_number, m.full_name, m.role, m.department, m.account_status, " +
            "COUNT(l.loan_id) AS total_loans, " +
            "SUM(CASE WHEN l.return_date IS NULL THEN 1 ELSE 0 END) AS active_loans, " +
            "COALESCE(SUM(CASE WHEN f.payment_status = 'UNPAID' THEN f.amount_php ELSE 0 END), 0.00) AS unpaid_fines_php " +
            "FROM members m " +
            "LEFT JOIN loans l ON m.member_id = l.member_id " +
            "LEFT JOIN fines f ON l.loan_id = f.loan_id " +
            "WHERE m.role IN ('STUDENT', 'FACULTY') "
        );
        if (deptFilter != null && !"ALL".equalsIgnoreCase(deptFilter)) {
            sql.append("AND m.department = ? ");
        }
        sql.append("GROUP BY m.member_id, m.school_id_number, m.full_name, m.role, m.department, m.account_status ");
        sql.append("HAVING total_loans > 0 ORDER BY unpaid_fines_php DESC, total_loans DESC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            if (deptFilter != null && !"ALL".equalsIgnoreCase(deptFilter)) {
                stmt.setString(1, deptFilter);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                        rs.getString("member_id"),
                        rs.getString("school_id_number"),
                        rs.getString("full_name"),
                        rs.getString("role"),
                        rs.getString("department"),
                        rs.getString("account_status"),
                        rs.getInt("total_loans"),
                        rs.getInt("active_loans"),
                        rs.getBigDecimal("unpaid_fines_php")
                    });
                }
            }
        }
        return rows;
    }

    public List<Object[]> getMostBorrowedBooksReport(String genreFilter, int minBorrows) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT b.book_id, b.title, CONCAT(a.first_name, ' ', a.last_name) AS author_name, b.genre, " +
            "COUNT(DISTINCT bc.copy_id) AS total_copies, " +
            "SUM(CASE WHEN bc.availability_status = 'AVAILABLE' THEN 1 ELSE 0 END) AS available_copies, " +
            "COUNT(l.loan_id) AS times_borrowed, " +
            "ROUND(COUNT(l.loan_id) / NULLIF(COUNT(DISTINCT bc.copy_id), 0), 2) AS turnover_per_copy " +
            "FROM books b " +
            "INNER JOIN authors a ON b.author_id = a.author_id " +
            "LEFT JOIN book_copies bc ON b.book_id = bc.book_id " +
            "LEFT JOIN loans l ON bc.copy_id = l.copy_id " +
            "WHERE 1=1 "
        );
        if (genreFilter != null && !"ALL".equalsIgnoreCase(genreFilter)) {
            sql.append("AND b.genre = ? ");
        }
        sql.append("GROUP BY b.book_id, b.title, author_name, b.genre ");
        sql.append("HAVING COUNT(l.loan_id) >= ? ");
        sql.append("ORDER BY times_borrowed DESC, b.title ASC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (genreFilter != null && !"ALL".equalsIgnoreCase(genreFilter)) {
                stmt.setString(idx++, genreFilter);
            }
            stmt.setInt(idx, Math.max(1, minBorrows));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                        rs.getString("book_id"),
                        rs.getString("title"),
                        rs.getString("author_name"),
                        rs.getString("genre"),
                        rs.getInt("total_copies"),
                        rs.getInt("available_copies"),
                        rs.getInt("times_borrowed"),
                        rs.getDouble("turnover_per_copy")
                    });
                }
            }
        }
        return rows;
    }

    public List<Object[]> getCopyConditionAuditReport() throws SQLException {
        String sql =
            "SELECT b.genre, bc.condition_status, bc.availability_status, COUNT(bc.copy_id) AS copy_count " +
            "FROM book_copies bc " +
            "INNER JOIN books b ON bc.book_id = b.book_id " +
            "GROUP BY b.genre, bc.condition_status, bc.availability_status " +
            "ORDER BY b.genre ASC, bc.condition_status ASC, bc.availability_status ASC";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                rows.add(new Object[]{
                    rs.getString("genre"),
                    rs.getString("condition_status"),
                    rs.getString("availability_status"),
                    rs.getInt("copy_count")
                });
            }
        }
        return rows;
    }

    public List<Object[]> getOverdueAgingReport(String viewerRole) throws SQLException {
        String sql =
            "SELECT l.loan_id, m.member_id, m.full_name, m.email, b.book_id, b.title, bc.barcode, l.due_date, " +
            "DATEDIFF(CURDATE(), l.due_date) AS days_overdue, " +
            "COALESCE(f.amount_php, DATEDIFF(CURDATE(), l.due_date) * 10.00) AS accrued_fine_php, " +
            "COALESCE(f.payment_status, 'PENDING_ASSESSMENT') AS fine_status " +
            "FROM loans l " +
            "INNER JOIN members m ON l.member_id = m.member_id " +
            "INNER JOIN book_copies bc ON l.copy_id = bc.copy_id " +
            "INNER JOIN books b ON bc.book_id = b.book_id " +
            "LEFT JOIN fines f ON l.loan_id = f.loan_id " +
            "WHERE l.return_date IS NULL AND l.due_date < CURDATE() " +
            "ORDER BY days_overdue DESC, m.full_name ASC";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                rows.add(new Object[]{
                    rs.getString("loan_id"),
                    rs.getString("member_id"),
                    rs.getString("full_name"),
                    SecurityUtil.maskEmail(rs.getString("email"), viewerRole),
                    rs.getString("title"),
                    rs.getString("barcode"),
                    rs.getDate("due_date").toLocalDate(),
                    rs.getInt("days_overdue"),
                    rs.getBigDecimal("accrued_fine_php"),
                    rs.getString("fine_status")
                });
            }
        }
        return rows;
    }

    public List<Object[]> getZeroStockProcurementReport() throws SQLException {
        String sql =
            "SELECT b.book_id, b.isbn, b.title, b.genre, " +
            "(SELECT COUNT(*) FROM book_copies bc WHERE bc.book_id = b.book_id) AS owned_copies, " +
            "(SELECT COUNT(*) FROM loans l INNER JOIN book_copies bc ON l.copy_id = bc.copy_id WHERE bc.book_id = b.book_id) AS total_borrows " +
            "FROM books b " +
            "WHERE NOT EXISTS (SELECT 1 FROM book_copies bc WHERE bc.book_id = b.book_id AND bc.availability_status = 'AVAILABLE') " +
            "AND (SELECT COUNT(*) FROM loans l INNER JOIN book_copies bc ON l.copy_id = bc.copy_id WHERE bc.book_id = b.book_id) >= " +
            "(SELECT AVG(cnt) FROM (SELECT COUNT(l2.loan_id) AS cnt FROM books b2 LEFT JOIN book_copies bc2 ON b2.book_id = bc2.book_id LEFT JOIN loans l2 ON bc2.copy_id = l2.copy_id GROUP BY b2.book_id) t) " +
            "ORDER BY total_borrows DESC, b.title ASC";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                rows.add(new Object[]{
                    rs.getString("book_id"),
                    rs.getString("isbn"),
                    rs.getString("title"),
                    rs.getString("genre"),
                    rs.getInt("owned_copies"),
                    rs.getInt("total_borrows")
                });
            }
        }
        return rows;
    }

    public List<Object[]> getDeptGenreMatrixReport() throws SQLException {
        String sql =
            "SELECT m.department, b.genre, COUNT(l.loan_id) AS genre_loans, " +
            "ROUND((COUNT(l.loan_id) * 100.0) / (SELECT COUNT(*) FROM loans l2 INNER JOIN members m2 ON l2.member_id = m2.member_id WHERE m2.department = m.department), 2) AS dept_share_pct " +
            "FROM loans l " +
            "INNER JOIN members m ON l.member_id = m.member_id " +
            "INNER JOIN book_copies bc ON l.copy_id = bc.copy_id " +
            "INNER JOIN books b ON bc.book_id = b.book_id " +
            "GROUP BY m.department, b.genre " +
            "ORDER BY m.department ASC, genre_loans DESC";

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                rows.add(new Object[]{
                    rs.getString("department"),
                    rs.getString("genre"),
                    rs.getInt("genre_loans"),
                    rs.getDouble("dept_share_pct") + "%"
                });
            }
        }
        return rows;
    }
}