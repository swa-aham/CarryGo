package com.carrygo.repository;

import com.carrygo.entity.PackageRequest;
import com.carrygo.enums.PackageStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;

public interface PackageRequestRepository extends JpaRepository<PackageRequest, Long>, JpaSpecificationExecutor<PackageRequest> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PackageRequest p where p.id = :id")
    java.util.Optional<PackageRequest> findByIdForUpdate(@Param("id") Long id);
    Page<PackageRequest> findBySenderIdOrderByCreatedAtDesc(Long senderId, Pageable pageable);
    @Query("select p from PackageRequest p where p.status in :statuses and p.deliveryDeadline >= :departure " +
            "and lower(p.sourceCity) = lower(:source) and lower(p.destinationCity) = lower(:destination) order by p.deliveryDeadline")
    List<PackageRequest> findMatches(@Param("statuses") List<PackageStatus> statuses, @Param("departure") LocalDate departure,
            @Param("source") String source, @Param("destination") String destination);
}
