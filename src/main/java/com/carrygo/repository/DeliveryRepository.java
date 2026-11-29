package com.carrygo.repository;

import com.carrygo.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Delivery d where d.id = :id")
    java.util.Optional<Delivery> findByIdForUpdate(@Param("id") Long id);
    List<Delivery> findByPackageRequestSenderIdOrderByUpdatedAtDesc(Long senderId);
    List<Delivery> findByOfferTripTravelerIdOrderByUpdatedAtDesc(Long travelerId);
}
