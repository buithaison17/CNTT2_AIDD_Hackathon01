package com.cateringbox.controller;

import com.cateringbox.dto.ChangeQuantityRequest;
import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.dto.DeliverOrderRequest;
import com.cateringbox.model.MealOrder;
import com.cateringbox.model.QuantityChangeLog;
import com.cateringbox.service.MealOrderService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class MealOrderController {
  private final MealOrderService mealOrderService;

  public MealOrderController(MealOrderService mealOrderService) {
    this.mealOrderService = mealOrderService;
  }

  @GetMapping
  public Map<String, List<MealOrder>> listOrders(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String date) {
    return Map.of("orders", mealOrderService.listOrders(status, date));
  }

  @PostMapping
  public ResponseEntity<Map<String, MealOrder>> createOrder(@RequestBody CreateOrderRequest request) {
    MealOrder created = mealOrderService.createOrder(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("order", created));
  }

  @GetMapping("/{id}")
  public Map<String, Object> getOrderDetail(@PathVariable Long id) {
    return mealOrderService.getOrderDetail(id);
  }

  @GetMapping("/{id}/history")
  public Map<String, List<QuantityChangeLog>> getOrderHistory(@PathVariable Long id) {
    return Map.of("history", mealOrderService.getOrderHistory(id));
  }

  @PostMapping("/{id}/confirm")
  public Map<String, MealOrder> confirmOrder(@PathVariable Long id) {
    return Map.of("order", mealOrderService.confirmOrder(id));
  }

  @PostMapping("/{id}/quantity")
  public Map<String, Object> changeQuantity(
      @PathVariable Long id,
      @RequestBody(required = false) ChangeQuantityRequest request) {
    Integer newQuantity = request != null ? request.getNewQuantity() : null;
    return mealOrderService.changeQuantity(id, newQuantity);
  }

  @PostMapping("/{id}/deliver")
  public Map<String, MealOrder> deliverOrder(
      @PathVariable Long id,
      @RequestBody(required = false) DeliverOrderRequest request) {
    Integer lateMinutes = request != null ? request.getLateMinutes() : null;
    return Map.of("order", mealOrderService.deliverOrder(id, lateMinutes));
  }
}
