package com.carrygo.entity;

import com.carrygo.enums.TripStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity @Table(name = "trips")
@Getter @Setter @NoArgsConstructor
public class Trip {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "traveler_id", nullable = false)
    private User traveler;
    @Column(name = "source_city", nullable = false, length = 100)
    private String sourceCity;
    @Column(name = "destination_city", nullable = false, length = 100)
    private String destinationCity;
    @Column(name = "departure_date", nullable = false)
    private LocalDate departureDate;
    @Column(name = "available_weight_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal availableWeightKg;
    @Column(columnDefinition = "text")
    private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private TripStatus status = TripStatus.ACTIVE;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
