package com.eventmgmt.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Audit log entry capturing user, event, and payment actions displayed in the
 * administrator dashboard's live activity feed.
 */
@Entity
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 500)
    private String message;

    private LocalDateTime createdAt = LocalDateTime.now();

    public ActivityLog() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public ActivityLog(String message) { this.message = message; }
}
