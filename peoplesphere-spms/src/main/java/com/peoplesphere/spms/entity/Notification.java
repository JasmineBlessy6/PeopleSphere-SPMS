package com.peoplesphere.spms.entity;

import com.peoplesphere.spms.enums.NotificationType;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = @Index(name = "idx_notif_recipient", columnList = "recipient_id,is_read"))
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "recipient_id", nullable = false)
    private Employee recipient;

    @Enumerated(EnumType.STRING)
    @Column(name = "notif_type", nullable = false, length = 15)
    private NotificationType type;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(length = 200)
    private String link;

    @Column(name = "is_read", nullable = false)
    private boolean readFlag = false;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Notification() {}
    public Notification(Employee recipient, NotificationType type, String title, String message, String link, LocalDateTime createdAt) {
        this.recipient = recipient; this.type = type; this.title = title; this.message = message; this.link = link; this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Employee getRecipient() { return recipient; }
    public NotificationType getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getLink() { return link; }
    public boolean isRead() { return readFlag; } public void setRead(boolean v) { this.readFlag = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
