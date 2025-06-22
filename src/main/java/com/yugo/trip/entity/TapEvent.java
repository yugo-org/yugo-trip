package com.yugo.trip.entity;


import com.yugo.trip.entity.enums.TapMethod;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.awt.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.yugo.trip.entity.enums.TapType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "tap_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TapEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID tapId;

    @Column(nullable = false)
    private UUID tripId;

    @Column(nullable = false)
    private UUID stopId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TapType type;

    private String deviceId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TapMethod method;

    @Column(columnDefinition = "geography(Point, 4326)")
    private Point location;

    @Column(nullable = false)
    private Instant recordedAt;

    @Column(columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> metadata;

    


}
