package com.example.test_student_management.repository;

import com.example.test_student_management.model.AuditLog;
import com.example.test_student_management.util.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AuditLogRepository {

    private static final ZoneId PHT = ZoneId.of("Asia/Manila");

    private static final ExecutorService BACKGROUND =
            Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "audit-log-writer");
                t.setDaemon(true);   // dies with the JVM — no hanging threads
                return t;
            });

    public void logAsync(String username, String action, String targetInfo) {
        BACKGROUND.submit(() -> {

            String sql = "INSERT INTO audit_logs (username, action, target_info, created_at) VALUES (?, ?, ?, ?)";

            try (Connection conn = Database.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setString(1, username);
                ps.setString(2, action);
                ps.setString(3, targetInfo);

                ps.setTimestamp(4,
                        java.sql.Timestamp.valueOf(
                                java.time.LocalDateTime.now(PHT)
                        )
                );

                ps.executeUpdate();

            } catch (SQLException e) {
                System.err.println("[AuditLog] Failed to write log: " + e.getMessage());
            }
        });
    }

    public List<AuditLog> findAll() throws SQLException {
        String sql = "SELECT id, username, action, target_info, created_at " +
                     "FROM audit_logs ORDER BY created_at DESC";
        List<AuditLog> logs = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                logs.add(new AuditLog(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("action"),
                        rs.getString("target_info"),
                        rs.getTimestamp("created_at").toInstant().atZone(PHT).toLocalDateTime()
                ));
            }
        }
        return logs;
    }

    public List<AuditLog> findPage(int limit, int offset) throws SQLException {
        String sql = "SELECT id, username, action, target_info, created_at " +
                     "FROM audit_logs ORDER BY created_at DESC LIMIT ? OFFSET ?";
        List<AuditLog> logs = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(new AuditLog(
                            rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("action"),
                            rs.getString("target_info"),
                            rs.getTimestamp("created_at").toInstant().atZone(PHT).toLocalDateTime()
                    ));
                }
            }
        }
        return logs;
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM audit_logs";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("total") : 0;
        }
    }
}
