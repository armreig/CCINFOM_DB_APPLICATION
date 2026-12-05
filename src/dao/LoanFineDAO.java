package dao;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;
import util.IdGeneratorUtil;
import util.ValidationUtil;

public class LoanFineDAO {

    public List<Object[]> searchLoans(String keyword, String stateFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT l.loan_id, l.copy_id, bc.barcode, b.title, l.member_id, m.full_name, " +
            "l.borrow_date, l.due_date, l.return_date, l.renewal_count, " +
            "CASE " +
            "  WHEN l.return_date IS NOT NULL THEN 'RETURNED' " +
            "  WHEN l.due_date < CURDATE() THEN 'OVERDUE' " +
            "  ELSE 'ACTIVE' " +
            "END AS loan_state " +
            "FROM loans l " +
            "INNER JOIN book_copies bc ON l.copy_id = bc.copy_id " +
            "INNER JOIN books b ON bc.book_id = b.book_id " +
            "INNER JOIN members m ON l.member_id = m.member_id " +
            "WHERE 1=1 "
        );
        List<Object> params = new ArrayList<>();

        if (ValidationUtil.isNotBlank(keyword)) {
            sql.append("AND (l.loan_id LIKE ? OR l.copy_id LIKE ? OR bc.barcode LIKE ? OR l.member_id LIKE ? OR m.full_name LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            for (int i = 0; i < 5; i++) params.add(kw);
        }
        if ("ACTIVE".equalsIgnoreCase(stateFilter)) {
            sql.append("AND l.return_date IS NULL AND l.due_date >= CURDATE() ");
        } else if ("OVERDUE".equalsIgnoreCase(stateFilter)) {
            sql.append("AND l.return_date IS NULL AND l.due_date < CURDATE() ");
        } else if ("RETURNED".equalsIgnoreCase(stateFilter)) {
            sql.append("AND l.return_date IS NOT NULL ");
        }
        sql.append("ORDER BY l.borrow_date DESC, l.loan_id DESC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) stmt.setObject(i + 1, params.get(i));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Date ret = rs.getDate("return_date");
                    rows.add(new Object[]{
                        rs.getString("loan_id"),
                        rs.getString("copy_id"),
                        rs.getString("barcode"),
                        rs.getString("title"),
                        rs.getString("member_id"),
                        rs.getString("full_name"),
                        rs.getDate("borrow_date").toLocalDate(),
                        rs.getDate("due_date").toLocalDate(),
                        ret != null ? ret.toLocalDate() : "Checked Out",
                        rs.getInt("renewal_count"),
                        rs.getString("loan_state")
                    });
                }
            }
        }
        return rows;
    }

    public String checkoutBook(String copyId, String memberId, String staffId, int loanDays) throws SQLException {
        if (!ValidationUtil.isValidCopyId(copyId) || !ValidationUtil.isValidMemberId(memberId)) {
            throw new IllegalArgumentException("Copy ID (CPY-XXXX) and Member ID (MEM-XXXX) must be valid.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Validate Member eligibility
                String memSql = "SELECT account_status FROM members WHERE member_id = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(memSql)) {
                    ps.setString(1, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Member " + memberId + " does not exist.");
                        if (!"ACTIVE".equalsIgnoreCase(rs.getString("account_status"))) {
                            throw new SQLException("Member " + memberId + " is " + rs.getString("account_status") + " and cannot borrow.");
                        }
                    }
                }

                // 2. Check unpaid fines
                String fineSql = "SELECT COUNT(*) FROM fines f INNER JOIN loans l ON f.loan_id = l.loan_id " +
                                 "WHERE l.member_id = ? AND f.payment_status = 'UNPAID'";
                try (PreparedStatement ps = conn.prepareStatement(fineSql)) {
                    ps.setString(1, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new SQLException("Checkout blocked: Member has unpaid fines that must be settled first.");
                        }
                    }
                }

                // 3. Check max 3 concurrent active loans
                String activeSql = "SELECT COUNT(*) FROM loans WHERE member_id = ? AND return_date IS NULL";
                try (PreparedStatement ps = conn.prepareStatement(activeSql)) {
                    ps.setString(1, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) >= 3) {
                            throw new SQLException("Checkout blocked: Member already holds the maximum of 3 active loans.");
                        }
                    }
                }

                // 4. Lock and verify Copy availability
                String copySql = "SELECT availability_status FROM book_copies WHERE copy_id = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(copySql)) {
                    ps.setString(1, copyId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Physical copy " + copyId + " does not exist.");
                        if (!"AVAILABLE".equalsIgnoreCase(rs.getString("availability_status"))) {
                            throw new SQLException("Copy " + copyId + " is currently " + rs.getString("availability_status") + ".");
                        }
                    }
                }

                // 5. Insert Loan and Update Copy status atomically
                String newLoanId = IdGeneratorUtil.nextId(conn, "loans", "loan_id", "LON");
                LocalDate today = LocalDate.now();
                LocalDate due = today.plusDays(loanDays > 0 ? loanDays : 14);

                String insLoan = "INSERT INTO loans (loan_id, copy_id, member_id, issued_by_member_id, borrow_date, due_date, return_date, renewal_count) " +
                                 "VALUES (?, ?, ?, ?, ?, ?, NULL, 0)";
                try (PreparedStatement ps = conn.prepareStatement(insLoan)) {
                    ps.setString(1, newLoanId);
                    ps.setString(2, copyId);
                    ps.setString(3, memberId);
                    ps.setString(4, staffId);
                    ps.setDate(5, Date.valueOf(today));
                    ps.setDate(6, Date.valueOf(due));
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement("UPDATE book_copies SET availability_status = 'BORROWED' WHERE copy_id = ?")) {
                    ps.setString(1, copyId);
                    ps.executeUpdate();
                }

                conn.commit();
                return newLoanId;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public LocalDate renewLoan(String loanId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "SELECT member_id, due_date, return_date, renewal_count FROM loans WHERE loan_id = ? FOR UPDATE";
                String memberId;
                LocalDate currentDue;
                int renewals;

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, loanId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Loan " + loanId + " not found.");
                        if (rs.getDate("return_date") != null) throw new SQLException("Cannot renew a loan that has already been returned.");
                        memberId = rs.getString("member_id");
                        currentDue = rs.getDate("due_date").toLocalDate();
                        renewals = rs.getInt("renewal_count");
                    }
                }

                if (renewals >= 2) throw new SQLException("Maximum renewal limit (2 renewals) reached.");
                if (LocalDate.now().isAfter(currentDue)) throw new SQLException("Overdue loans cannot be renewed. Return the book first.");

                LocalDate newDue = currentDue.plusDays(7);
                try (PreparedStatement upd = conn.prepareStatement("UPDATE loans SET due_date = ?, renewal_count = renewal_count + 1 WHERE loan_id = ?")) {
                    upd.setDate(1, Date.valueOf(newDue));
                    upd.setString(2, loanId);
                    upd.executeUpdate();
                }

                conn.commit();
                return newDue;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public String returnBook(String loanId, String returnedCondition) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String copyId;
                LocalDate dueDate;
                String sql = "SELECT copy_id, due_date, return_date FROM loans WHERE loan_id = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, loanId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Loan " + loanId + " not found.");
                        if (rs.getDate("return_date") != null) throw new SQLException("This loan is already marked as returned.");
                        copyId = rs.getString("copy_id");
                        dueDate = rs.getDate("due_date").toLocalDate();
                    }
                }

                LocalDate today = LocalDate.now();
                try (PreparedStatement updLoan = conn.prepareStatement("UPDATE loans SET return_date = ? WHERE loan_id = ?")) {
                    updLoan.setDate(1, Date.valueOf(today));
                    updLoan.setString(2, loanId);
                    updLoan.executeUpdate();
                }

                boolean isDamaged = "DAMAGED".equalsIgnoreCase(returnedCondition);
                String nextAvail = isDamaged ? "MAINTENANCE" : "AVAILABLE";
                try (PreparedStatement updCopy = conn.prepareStatement(
                        "UPDATE book_copies SET condition_status = ?, availability_status = ? WHERE copy_id = ?")) {
                    updCopy.setString(1, returnedCondition);
                    updCopy.setString(2, nextAvail);
                    updCopy.setString(3, copyId);
                    updCopy.executeUpdate();
                }

                long overdueDays = ChronoUnit.DAYS.between(dueDate, today);
                String fineSummary = "Returned on time with no penalties.";

                if (overdueDays > 0 || isDamaged) {
                    BigDecimal overdueAmt = overdueDays > 0 ? BigDecimal.valueOf(overdueDays * 10.00) : BigDecimal.ZERO;
                    BigDecimal damageAmt = isDamaged ? BigDecimal.valueOf(250.00) : BigDecimal.ZERO;
                    BigDecimal totalFine = overdueAmt.add(damageAmt);
                    String reason = isDamaged ? "DAMAGED_BOOK" : "OVERDUE";

                    // Insert or update existing fine record
                    String checkFine = "SELECT fine_id FROM fines WHERE loan_id = ?";
                    String existingFineId = null;
                    try (PreparedStatement chk = conn.prepareStatement(checkFine)) {
                        chk.setString(1, loanId);
                        try (ResultSet rs = chk.executeQuery()) {
                            if (rs.next()) existingFineId = rs.getString("fine_id");
                        }
                    }

                    if (existingFineId == null) {
                        String newFineId = IdGeneratorUtil.nextId(conn, "fines", "fine_id", "FIN");
                        String insFine = "INSERT INTO fines (fine_id, loan_id, fine_reason, amount_php, payment_status, assessed_date, paid_date) " +
                                         "VALUES (?, ?, ?, ?, 'UNPAID', ?, NULL)";
                        try (PreparedStatement ps = conn.prepareStatement(insFine)) {
                            ps.setString(1, newFineId);
                            ps.setString(2, loanId);
                            ps.setString(3, reason);
                            ps.setBigDecimal(4, totalFine);
                            ps.setDate(5, Date.valueOf(today));
                            ps.executeUpdate();
                        }
                        fineSummary = String.format("Fine %s assessed: PHP %.2f (%s)", newFineId, totalFine, reason);
                    } else {
                        String updFine = "UPDATE fines SET fine_reason = ?, amount_php = ?, assessed_date = ? WHERE fine_id = ?";
                        try (PreparedStatement ps = conn.prepareStatement(updFine)) {
                            ps.setString(1, reason);
                            ps.setBigDecimal(2, totalFine);
                            ps.setDate(3, Date.valueOf(today));
                            ps.setString(4, existingFineId);
                            ps.executeUpdate();
                        }
                        fineSummary = String.format("Fine %s updated: PHP %.2f (%s)", existingFineId, totalFine, reason);
                    }
                }

                conn.commit();
                return fineSummary;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<Object[]> getAllFines(String statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT f.fine_id, f.loan_id, m.member_id, m.full_name, f.fine_reason, f.amount_php, f.payment_status, f.assessed_date, f.paid_date " +
            "FROM fines f " +
            "INNER JOIN loans l ON f.loan_id = l.loan_id " +
            "INNER JOIN members m ON l.member_id = m.member_id " +
            "WHERE 1=1 "
        );
        if (ValidationUtil.isNotBlank(statusFilter) && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND f.payment_status = ? ");
        }
        sql.append("ORDER BY f.assessed_date DESC, f.fine_id DESC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            if (ValidationUtil.isNotBlank(statusFilter) && !"ALL".equalsIgnoreCase(statusFilter)) {
                stmt.setString(1, statusFilter);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Date paid = rs.getDate("paid_date");
                    rows.add(new Object[]{
                        rs.getString("fine_id"),
                        rs.getString("loan_id"),
                        rs.getString("member_id"),
                        rs.getString("full_name"),
                        rs.getString("fine_reason"),
                        rs.getBigDecimal("amount_php"),
                        rs.getString("payment_status"),
                        rs.getDate("assessed_date").toLocalDate(),
                        paid != null ? paid.toLocalDate() : "-"
                    });
                }
            }
        }
        return rows;
    }

    public void settleFine(String fineId, String newStatus, String staffRole) throws SQLException {
        if ("WAIVED".equalsIgnoreCase(newStatus) && !"ADMIN".equalsIgnoreCase(staffRole)) {
            throw new SecurityException("Only an ADMIN (Head Librarian) may waive fines.");
        }
        String sql = "UPDATE fines SET payment_status = ?, paid_date = ? WHERE fine_id = ? AND payment_status = 'UNPAID'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newStatus);
            stmt.setDate(2, "PAID".equalsIgnoreCase(newStatus) ? Date.valueOf(LocalDate.now()) : null);
            stmt.setString(3, fineId);
            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Fine " + fineId + " is already settled or does not exist.");
            }
        }
    }
}