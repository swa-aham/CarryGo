package com.carrygo.repository;

import com.carrygo.entity.Offer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    @Query("select o.packageRequest.id from Offer o where o.id = :id")
    java.util.Optional<Long> findPackageIdByOfferId(@Param("id") Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Offer o where o.id = :id")
    java.util.Optional<Offer> findByIdForUpdate(@Param("id") Long id);
    boolean existsByTripIdAndPackageRequestId(Long tripId, Long packageId);
    List<Offer> findByPackageRequestIdOrderByCreatedAtDesc(Long packageId);
    List<Offer> findByPackageRequestSenderIdOrderByCreatedAtDesc(Long senderId);
    List<Offer> findByTripTravelerIdOrderByCreatedAtDesc(Long travelerId);
}
