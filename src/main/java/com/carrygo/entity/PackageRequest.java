package com.carrygo.entity;

import com.carrygo.enums.PackageStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity @Table(name = "package_requests")
@Getter @Setter @NoArgsConstructor
public class PackageRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;
    @Column(name = "source_city", nullable = false, length = 100)
    private String sourceCity;
    @Column(name = "destination_city", nullable = false, length = 100)
    private String destinationCity;
    @Column(nullable = false, columnDefinition = "text")
    private String description;
    @Column(name = "weight_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal weightKg;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal budget;
    @Column(name = "delivery_deadline", nullable = false)
    private LocalDate deliveryDeadline;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25)
    private PackageStatus status = PackageStatus.OPEN;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
