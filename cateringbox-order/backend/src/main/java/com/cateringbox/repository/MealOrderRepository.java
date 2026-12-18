package com.cateringbox.repository;

import com.cateringbox.model.MealOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MealOrderRepository extends JpaRepository<MealOrder, Long> {
  List<MealOrder> findAllByOrderByIdAsc();
}
