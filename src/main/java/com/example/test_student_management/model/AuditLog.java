package com.example.test_student_management.model;

import java.time.LocalDateTime;

public class AuditLog {
    private int id;
    private String username;
    private String action;       // ADD, UPDATE, DELETE
    private String targetInfo;   // e.g. "Juan Dela Cruz (2026-0001)"
    private LocalDateTime timestamp;

    public AuditLog() {}

    public AuditLog(int id, String username, String action, String targetInfo, LocalDateTime timestamp) {
        this.id = id;
        this.username = username;
        this.action = action;
        this.targetInfo = targetInfo;
        this.timestamp = timestamp;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getTargetInfo() { return targetInfo; }
    public void setTargetInfo(String targetInfo) { this.targetInfo = targetInfo; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
