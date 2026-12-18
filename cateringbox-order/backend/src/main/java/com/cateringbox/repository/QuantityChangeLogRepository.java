package com.cateringbox.repository;

import com.cateringbox.model.QuantityChangeLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuantityChangeLogRepository extends JpaRepository<QuantityChangeLog, Long> {
  List<QuantityChangeLog> findByOrderIdOrderByIdAsc(Long orderId);
}
