package com.carrygo.repository;

import com.carrygo.entity.PackageImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PackageImageRepository extends JpaRepository<PackageImage, Long> {
    List<PackageImage> findByPackageRequestIdOrderByDisplayOrderAsc(Long packageId);
    @Query("select image from PackageImage image where image.packageRequest.id in :packageIds order by image.displayOrder")
    List<PackageImage> findForPackages(@Param("packageIds") List<Long> packageIds);
    boolean existsByPackageRequestIdAndDisplayOrder(Long packageId, Integer displayOrder);
}
