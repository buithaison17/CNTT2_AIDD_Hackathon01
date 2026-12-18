package com.cateringbox.repository;

import com.cateringbox.model.MealOrder;
import com.cateringbox.model.OrderStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MealOrderRepository extends JpaRepository<MealOrder, Long> {
  List<MealOrder> findAllByOrderByIdAsc();

  List<MealOrder> findByDeliveryDateOrderByIdAsc(LocalDate deliveryDate);

  List<MealOrder> findByDeliveryDateAndStatusOrderByIdAsc(LocalDate deliveryDate, OrderStatus status);

  List<MealOrder> findByMenuItemIdAndDeliveryDateAndStatusIn(
      Long menuItemId, LocalDate deliveryDate, List<OrderStatus> statuses);
}
