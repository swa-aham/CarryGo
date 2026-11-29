package com.carrygo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "package_images", uniqueConstraints =
        @UniqueConstraint(name = "uq_package_image_display", columnNames = {"package_request_id", "display_order"}))
@Getter @Setter @NoArgsConstructor
public class PackageImage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "package_request_id", nullable = false)
    private PackageRequest packageRequest;
    @Column(name = "image_url", nullable = false, columnDefinition = "text")
    private String imageUrl;
    @Column(name = "public_id", nullable = false)
    private String publicId;
    @Column(length = 20)
    private String format;
    @Column(name = "file_size")
    private Long fileSize;
    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
