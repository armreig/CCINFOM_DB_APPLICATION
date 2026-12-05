package dao;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.Member;
import util.DBConnection;
import util.IdGeneratorUtil;
import util.SecurityUtil;
import util.ValidationUtil;

public class MemberDAO {

    public Member authenticate(String loginId, String plainPassword) throws SQLException {
        String sql = "SELECT * FROM members WHERE (member_id = ? OR email = ?) LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, loginId.trim());
            stmt.setString(2, loginId.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Member m = mapRow(rs);
                    if (!"ACTIVE".equalsIgnoreCase(m.getAccountStatus())) {
                        throw new SQLException("Account is " + m.getAccountStatus() + ". Contact a Head Librarian.");
                    }
                    if (SecurityUtil.verifyPassword(plainPassword, m.getPasswordHash())) {
                        return m;
                    }
                }
            }
        }
        return null;
    }

    public List<Member> searchMembers(String keyword, String roleFilter, String deptFilter, String statusFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM members WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (ValidationUtil.isNotBlank(keyword)) {
            sql.append("AND (member_id LIKE ? OR school_id_number LIKE ? OR full_name LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (ValidationUtil.isNotBlank(roleFilter) && !"ALL".equalsIgnoreCase(roleFilter)) {
            sql.append("AND role = ? ");
            params.add(roleFilter);
        }
        if (ValidationUtil.isNotBlank(deptFilter) && !"ALL".equalsIgnoreCase(deptFilter)) {
            sql.append("AND department = ? ");
            params.add(deptFilter);
        }
        if (ValidationUtil.isNotBlank(statusFilter) && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND account_status = ? ");
            params.add(statusFilter);
        }
        sql.append("ORDER BY full_name ASC, member_id ASC");

        List<Member> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public String registerMember(Member m, String plainPassword) throws SQLException {
        if (!ValidationUtil.isNotBlank(m.getSchoolIdNumber()) || !ValidationUtil.isNotBlank(m.getFullName())) {
            throw new IllegalArgumentException("School ID and Full Name are required.");
        }
        if (!ValidationUtil.isValidEmail(m.getEmail())) {
            throw new IllegalArgumentException("Invalid email format.");
        }
        if (!ValidationUtil.isValidPhPhone(m.getPhone())) {
            throw new IllegalArgumentException("Phone must match +63-9XX-XXXXXXX format.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Duplicate check
                String dupSql = "SELECT COUNT(*) FROM members WHERE school_id_number = ? OR email = ?";
                try (PreparedStatement chk = conn.prepareStatement(dupSql)) {
                    chk.setString(1, m.getSchoolIdNumber().trim());
                    chk.setString(2, m.getEmail().trim());
                    try (ResultSet rs = chk.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new SQLException("A member with that School ID or Email already exists.");
                        }
                    }
                }

                String newId = IdGeneratorUtil.nextId(conn, "members", "member_id", "MEM");
                String insertSql = "INSERT INTO members (member_id, school_id_number, full_name, email, phone, role, department, password_hash, account_status, registered_date) " +
                                   "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?)";
                try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                    ins.setString(1, newId);
                    ins.setString(2, m.getSchoolIdNumber().trim());
                    ins.setString(3, m.getFullName().trim());
                    ins.setString(4, m.getEmail().trim());
                    ins.setString(5, m.getPhone().trim());
                    ins.setString(6, m.getRole());
                    ins.setString(7, m.getDepartment());
                    ins.setString(8, SecurityUtil.hashSHA256(plainPassword));
                    ins.setDate(9, Date.valueOf(LocalDate.now()));
                    ins.executeUpdate();
                }

                conn.commit();
                return newId;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void updateMember(Member updated, String expectedCurrentStatus) throws SQLException {
        if (!ValidationUtil.isValidEmail(updated.getEmail()) || !ValidationUtil.isValidPhPhone(updated.getPhone())) {
            throw new IllegalArgumentException("Invalid email or phone format (+63-9XX-XXXXXXX).");
        }
        String sql = "UPDATE members SET full_name = ?, email = ?, phone = ?, department = ?, account_status = ? " +
                     "WHERE member_id = ? AND account_status = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, updated.getFullName().trim());
            stmt.setString(2, updated.getEmail().trim());
            stmt.setString(3, updated.getPhone().trim());
            stmt.setString(4, updated.getDepartment());
            stmt.setString(5, updated.getAccountStatus());
            stmt.setString(6, updated.getMemberId());
            stmt.setString(7, expectedCurrentStatus);

            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Update conflict: Member status changed in another session or record not found. Reload and try again.");
            }
        }
    }

    public void deleteMember(String memberId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            String depSql = "SELECT COUNT(*) FROM loans WHERE member_id = ? OR issued_by_member_id = ?";
            try (PreparedStatement chk = conn.prepareStatement(depSql)) {
                chk.setString(1, memberId);
                chk.setString(2, memberId);
                try (ResultSet rs = chk.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new SQLException("Cannot delete " + memberId + ": Historical loan records depend on this member. Set status to SUSPENDED or GRADUATED instead.");
                    }
                }
            }
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM members WHERE member_id = ?")) {
                del.setString(1, memberId);
                if (del.executeUpdate() == 0) {
                    throw new SQLException("Member record not found.");
                }
            }
        }
    }

    private Member mapRow(ResultSet rs) throws SQLException {
        return new Member(
            rs.getString("member_id"),
            rs.getString("school_id_number"),
            rs.getString("full_name"),
            rs.getString("email"),
            rs.getString("phone"),
            rs.getString("role"),
            rs.getString("department"),
            rs.getString("password_hash"),
            rs.getString("account_status"),
            rs.getDate("registered_date").toLocalDate()
        );
    }
}