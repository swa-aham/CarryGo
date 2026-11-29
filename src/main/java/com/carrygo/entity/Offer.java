package com.carrygo.entity;

import com.carrygo.enums.OfferStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "offers", uniqueConstraints =
        @UniqueConstraint(name = "uq_offer_trip_package", columnNames = {"trip_id", "package_request_id"}))
@Getter @Setter @NoArgsConstructor
public class Offer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false)
    private Trip trip;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "package_request_id", nullable = false)
    private PackageRequest packageRequest;
    @Column(name = "proposed_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal proposedPrice;
    @Column(columnDefinition = "text")
    private String message;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private OfferStatus status = OfferStatus.PENDING;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
