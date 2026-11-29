package com.carrygo.repository;

import com.carrygo.entity.DeliveryStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeliveryStatusHistoryRepository extends JpaRepository<DeliveryStatusHistory, Long> {
    List<DeliveryStatusHistory> findByDeliveryIdOrderByCreatedAtAsc(Long deliveryId);
}
