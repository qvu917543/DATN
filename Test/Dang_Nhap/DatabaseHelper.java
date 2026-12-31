package com.example.hr_ai_system.E2E.Login;

import java.sql.*;

public class DatabaseHelper {

    private static final String URL =
            "jdbc:postgresql://localhost:5432/hrm_db";

    // Username lấy từ kết quả Navicat
    private static final String USER = "postgres";

    // Thay bằng mật khẩu PostgreSQL của user postgres
    private static final String PASSWORD = "1234$";

    public static Timestamp getLastLogin(String email)
            throws SQLException {

        String sql = """
                SELECT last_login
                FROM public.users
                WHERE email = ?
                """;

        try (Connection conn =
                     DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getTimestamp("last_login");
                }

                throw new SQLException(
                        "Không tìm thấy tài khoản: " + email
                );
            }
        }
    }
}