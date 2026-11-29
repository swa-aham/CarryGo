package com.carrygo.entity;

import com.carrygo.enums.DeliveryStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;

@Entity @Table(name = "deliveries")
@Getter @Setter @NoArgsConstructor
public class Delivery {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_id", nullable = false, unique = true)
    private Offer offer;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "package_request_id", nullable = false, unique = true)
    private PackageRequest packageRequest;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25)
    private DeliveryStatus status = DeliveryStatus.ACCEPTED;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
