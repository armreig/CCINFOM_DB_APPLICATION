package util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class IdGeneratorUtil {

    public static String nextId(Connection conn, String tableName, String idColumn, String prefix) throws SQLException {
        String sql = "SELECT MAX(" + idColumn + ") FROM " + tableName;
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            int nextNum = 1;
            if (rs.next() && rs.getString(1) != null) {
                String maxId = rs.getString(1); // e.g., "MEM-0300"
                String numericPart = maxId.substring(prefix.length() + 1);
                nextNum = Integer.parseInt(numericPart) + 1;
            }
            return String.format("%s-%04d", prefix, nextNum);
        }
    }
}