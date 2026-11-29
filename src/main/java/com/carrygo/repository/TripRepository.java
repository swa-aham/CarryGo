package com.carrygo.repository;

import com.carrygo.entity.Trip;
import com.carrygo.enums.TripStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long>, JpaSpecificationExecutor<Trip> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id")
    java.util.Optional<Trip> findByIdForUpdate(@Param("id") Long id);
    Page<Trip> findByTravelerIdOrderByDepartureDateAsc(Long travelerId, Pageable pageable);
    @Query("select t from Trip t where t.status = :status and t.departureDate >= :today and t.departureDate <= :deadline " +
            "and t.availableWeightKg >= :weight and lower(t.sourceCity) = lower(:source) " +
            "and lower(t.destinationCity) = lower(:destination) order by t.departureDate")
    List<Trip> findMatches(@Param("status") TripStatus status, @Param("today") LocalDate today,
            @Param("deadline") LocalDate deadline,
            @Param("weight") BigDecimal weight, @Param("source") String source, @Param("destination") String destination);
}
