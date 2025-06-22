package com.yugo.trip.entity;


import com.vladmihalcea.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.yugo.trip.entity.enums.AuditAction;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Type;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "trip_audit_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TripAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "log_id", nullable = false, updatable = false)
    private UUID id;

    @Column(nullable = false)
    private UUID tripId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    @Column(nullable = false)
    private UUID performedBy;

    @Type(JsonType.class)
    @Column(name = "old_value", columnDefinition = "jsonb")
    private String oldValue;

    @Type(JsonType.class)
    @Column(name = "new_value", columnDefinition = "jsonb")
    private String newValue;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}


