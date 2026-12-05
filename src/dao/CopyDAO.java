package dao;

import model.BookCopy;
import util.DBConnection;
import util.IdGeneratorUtil;
import util.ValidationUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CopyDAO {

    /**
     * Searches physical copies joined with book title.
     * Returns Object[] rows: [copy_id, book_id, title, barcode, condition_status, availability_status, acquired_date]
     */
    public List<Object[]> searchCopies(String keyword, String conditionFilter, String availFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT bc.copy_id, bc.book_id, b.title, bc.barcode, bc.condition_status, bc.availability_status, bc.acquired_date " +
            "FROM book_copies bc " +
            "INNER JOIN books b ON bc.book_id = b.book_id " +
            "WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        if (ValidationUtil.isNotBlank(keyword)) {
            sql.append("AND (bc.copy_id LIKE ? OR bc.barcode LIKE ? OR bc.book_id LIKE ? OR b.title LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            for (int i = 0; i < 4; i++) params.add(kw);
        }
        if (ValidationUtil.isNotBlank(conditionFilter) && !"ALL".equalsIgnoreCase(conditionFilter)) {
            sql.append("AND bc.condition_status = ? ");
            params.add(conditionFilter);
        }
        if (ValidationUtil.isNotBlank(availFilter) && !"ALL".equalsIgnoreCase(availFilter)) {
            sql.append("AND bc.availability_status = ? ");
            params.add(availFilter);
        }
        sql.append("ORDER BY bc.book_id ASC, bc.copy_id ASC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) stmt.setObject(i + 1, params.get(i));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                        rs.getString("copy_id"),
                        rs.getString("book_id"),
                        rs.getString("title"),
                        rs.getString("barcode"),
                        rs.getString("condition_status"),
                        rs.getString("availability_status"),
                        rs.getDate("acquired_date").toLocalDate()
                    });
                }
            }
        }
        return rows;
    }

    public String addCopy(BookCopy copy) throws SQLException {
        if (!ValidationUtil.isValidBookId(copy.getBookId())) {
            throw new IllegalArgumentException("Book ID must match BOK-XXXX format.");
        }
        if (!ValidationUtil.isNotBlank(copy.getBarcode())) {
            throw new IllegalArgumentException("Barcode is required.");
        }
        try (Connection conn = DBConnection.getConnection()) {
            String newId = IdGeneratorUtil.nextId(conn, "book_copies", "copy_id", "CPY");
            String sql = "INSERT INTO book_copies (copy_id, book_id, barcode, condition_status, availability_status, acquired_date) " +
                         "VALUES (?, ?, ?, ?, 'AVAILABLE', ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, newId);
                stmt.setString(2, copy.getBookId().trim());
                stmt.setString(3, copy.getBarcode().trim());
                stmt.setString(4, copy.getConditionStatus() != null ? copy.getConditionStatus() : "NEW");
                stmt.setDate(5, Date.valueOf(copy.getAcquiredDate() != null ? copy.getAcquiredDate() : LocalDate.now()));
                stmt.executeUpdate();
            }
            return newId;
        }
    }

    public void updateCopyStatus(String copyId, String newCondition, String newAvailability, String expectedAvailability) throws SQLException {
        if ("BORROWED".equalsIgnoreCase(expectedAvailability) && !"BORROWED".equalsIgnoreCase(newAvailability)) {
            throw new SQLException("Cannot manually change availability of a BORROWED copy. Process a Book Return in Circulation instead.");
        }
        String sql = "UPDATE book_copies SET condition_status = ?, availability_status = ? WHERE copy_id = ? AND availability_status = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newCondition);
            stmt.setString(2, newAvailability);
            stmt.setString(3, copyId);
            stmt.setString(4, expectedAvailability);
            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Update conflict: Copy status changed in another session. Please refresh.");
            }
        }
    }

    public void deleteCopy(String copyId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement chk = conn.prepareStatement("SELECT COUNT(*) FROM loans WHERE copy_id = ?")) {
                chk.setString(1, copyId);
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new SQLException("Cannot delete " + copyId + ": Loan history exists for this copy. Mark as RETIRED instead.");
                    }
                }
            }
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM book_copies WHERE copy_id = ?")) {
                del.setString(1, copyId);
                if (del.executeUpdate() == 0) throw new SQLException("Copy record not found.");
            }
        }
    }
}