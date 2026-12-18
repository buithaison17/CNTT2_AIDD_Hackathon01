package com.cateringbox.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.cateringbox.dto.CreateOrderRequest;
import com.cateringbox.dto.DailyReportResponse;
import com.cateringbox.exception.ApiException;
import com.cateringbox.model.MealOrder;
import com.cateringbox.model.MenuItem;
import com.cateringbox.model.OrderStatus;
import com.cateringbox.model.QuantityChangeLog;
import com.cateringbox.repository.MealOrderRepository;
import com.cateringbox.repository.MenuItemRepository;
import com.cateringbox.repository.QuantityChangeLogRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class MealOrderServiceTest {

  @Mock private MealOrderRepository mealOrderRepository;
  @Mock private MenuItemRepository menuItemRepository;
  @Mock private QuantityChangeLogRepository quantityChangeLogRepository;

  private MealOrderService service;

  @BeforeEach
  void setUp() {
    service =
        new MealOrderService(
            mealOrderRepository, menuItemRepository, quantityChangeLogRepository, "2026-12-16");
  }

  private MenuItem menu(Long id, String name, int price, int limit) {
    MenuItem m = new MenuItem();
    m.setId(id);
    m.setName(name);
    m.setUnitPrice(price);
    m.setDailyLimit(limit);
    return m;
  }

  private MealOrder order(
      Long id, MenuItem item, String date, int qty, OrderStatus status, int modifyCount, int addedAmt) {
    MealOrder o = new MealOrder();
    o.setId(id);
    o.setMenuItem(item);
    o.setCompanyName("Test Corp");
    o.setDeliveryDate(LocalDate.parse(date));
    o.setQuantity(qty);
    o.setUnitPrice(item.getUnitPrice());
    o.setBaseAmount(qty * item.getUnitPrice());
    o.setStatus(status);
    o.setModifyCount(modifyCount);
    o.setAddedAmount(addedAmt);
    return o;
  }

  @Test
  void calculateAddedFee_exactTiers() {
    assertEquals(450_000, MealOrderService.calculateAddedFee(45_000, 10));
    assertEquals(652_500, MealOrderService.calculateAddedFee(45_000, 15));
    assertEquals(649_000, MealOrderService.calculateAddedFee(55_000, 12));
    assertEquals(260_000, MealOrderService.calculateAddedFee(52_000, 5));
  }

  @Test
  void calculateServiceFee_roundingCeilingAndLateWaiver() {
    assertEquals(68_000, MealOrderService.calculateServiceFee(1_350_000, 0));
    assertEquals(62_000, MealOrderService.calculateServiceFee(1_224_000, 0));
    assertEquals(150_000, MealOrderService.calculateServiceFee(3_200_000, 0));
    assertEquals(68_000, MealOrderService.calculateServiceFee(1_350_000, 29));
    assertEquals(0, MealOrderService.calculateServiceFee(1_350_000, 30));
    assertEquals(0, MealOrderService.calculateServiceFee(1_350_000, 40));
  }

  @Test
  void calculateVatAmount_halfUpNearestThousand() {
    assertEquals(113_000, MealOrderService.calculateVatAmount(1_350_000, 68_000));
    assertEquals(101_000, MealOrderService.calculateVatAmount(1_200_000, 60_000));
    assertEquals(132_000, MealOrderService.calculateVatAmount(1_575_000, 79_000));
    assertEquals(112_000, MealOrderService.calculateVatAmount(1_400_000, 0));
    assertEquals(101_000, MealOrderService.calculateVatAmount(1_199_000, 60_000));
    assertEquals(50_000, MealOrderService.calculateVatAmount(600_000, 30_000));
    // Exact 500 remainder rounds UP: 8% of 631,250 = 50,500 -> 51,000
    assertEquals(51_000, MealOrderService.calculateVatAmount(631_250, 0));
  }

  @Test
  void calculateFillRatePercent_halfUp() {
    assertEquals(40, MealOrderService.calculateFillRatePercent(100, 250));
    assertEquals(38, MealOrderService.calculateFillRatePercent(90, 240));
    assertEquals(0, MealOrderService.calculateFillRatePercent(0, 250));
    assertEquals(0, MealOrderService.calculateFillRatePercent(10, 0));
  }

  @Test
  void createOrder_blocksOverRemainingAndAllowsExactRemainingWithoutMutatingMenuItem() {
    MenuItem item = menu(4L, "Veg", 40_000, 30);
    MealOrder existing = order(4L, item, "2026-12-19", 25, OrderStatus.PENDING, 0, 0);
    when(menuItemRepository.findById(4L)).thenReturn(Optional.of(item));
    when(mealOrderRepository.findByMenuItemIdAndDeliveryDateAndStatusIn(eq(4L), eq(LocalDate.parse("2026-12-19")), any()))
        .thenReturn(List.of(existing));

    CreateOrderRequest overReq = new CreateOrderRequest();
    overReq.setMenuItemId(4L);
    overReq.setCompanyName("Over Corp");
    overReq.setDeliveryDate("2026-12-19");
    overReq.setQuantity(10);

    ApiException ex = assertThrows(ApiException.class, () -> service.createOrder(overReq));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(30, item.getDailyLimit(), "MenuItem dailyLimit must never be mutated");

    CreateOrderRequest exactReq = new CreateOrderRequest();
    exactReq.setMenuItemId(4L);
    exactReq.setCompanyName("Exact Corp");
    exactReq.setDeliveryDate("2026-12-19");
    exactReq.setQuantity(5);
    when(mealOrderRepository.save(any(MealOrder.class))).thenAnswer(inv -> inv.getArgument(0));

    MealOrder created = service.createOrder(exactReq);
    assertEquals(5, created.getQuantity());
    assertEquals(200_000, created.getBaseAmount());
    assertEquals(30, item.getDailyLimit());
  }

  @Test
  void listOrders_combinesDateAndStatusAndRejectsInvalidDate() {
    MenuItem item = menu(1L, "Chicken", 45_000, 60);
    MealOrder o1 = order(5L, item, "2026-12-18", 40, OrderStatus.PENDING, 0, 0);
    MealOrder o2 = order(6L, item, "2026-12-18", 15, OrderStatus.CONFIRMED, 0, 0);
    when(mealOrderRepository.findByDeliveryDateOrderByIdAsc(LocalDate.parse("2026-12-18")))
        .thenReturn(List.of(o1, o2));

    List<MealOrder> filtered = service.listOrders("PENDING", "2026-12-18");
    assertEquals(1, filtered.size());
    assertEquals(5L, filtered.get(0).getId());

    ApiException badDate = assertThrows(ApiException.class, () -> service.listOrders(null, "2026-13-01"));
    assertEquals(HttpStatus.BAD_REQUEST, badDate.getStatus());
  }

  @Test
  void confirmOrder_allowsTodayAndBlocksPastOrNonPending() {
    MenuItem item = menu(2L, "Pork", 50_000, 50);
    MealOrder todayPending = order(2L, item, "2026-12-16", 20, OrderStatus.PENDING, 0, 0);
    when(mealOrderRepository.findById(2L)).thenReturn(Optional.of(todayPending));
    when(mealOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    MealOrder confirmed = service.confirmOrder(2L);
    assertEquals(OrderStatus.CONFIRMED, confirmed.getStatus());

    MealOrder pastPending = order(99L, item, "2026-12-15", 10, OrderStatus.PENDING, 0, 0);
    when(mealOrderRepository.findById(99L)).thenReturn(Optional.of(pastPending));
    assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> service.confirmOrder(99L)).getStatus());
  }

  @Test
  void changeQuantity_enforcesCutoffTodayLimitAndCalculatesFee() {
    MenuItem item = menu(3L, "Bun", 55_000, 40);
    MealOrder tomorrow = order(3L, item, "2026-12-17", 25, OrderStatus.CONFIRMED, 0, 0);
    when(mealOrderRepository.findById(3L)).thenReturn(Optional.of(tomorrow));

    ApiException cutoffEx = assertThrows(ApiException.class, () -> service.changeQuantity(3L, 30));
    assertEquals(HttpStatus.CONFLICT, cutoffEx.getStatus());

    MealOrder future = order(10L, item, "2026-12-21", 20, OrderStatus.CONFIRMED, 0, 0);
    when(mealOrderRepository.findById(10L)).thenReturn(Optional.of(future));
    when(mealOrderRepository.findByMenuItemIdAndDeliveryDateAndStatusIn(eq(3L), eq(LocalDate.parse("2026-12-21")), any()))
        .thenReturn(List.of(future));
    when(mealOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(quantityChangeLogRepository.findByOrderIdOrderByIdAsc(10L)).thenReturn(List.of(new QuantityChangeLog()));

    Map<String, Object> res = service.changeQuantity(10L, 32);
    assertEquals(649_000, res.get("fee"));
    assertEquals(32, future.getQuantity());
    assertEquals(1, future.getModifyCount());
    assertEquals(649_000, future.getAddedAmount());
    assertEquals(40, item.getDailyLimit());
  }

  @Test
  void deliverOrder_andDailyReport() {
    MenuItem item = menu(1L, "Chicken", 45_000, 60);
    MealOrder todayConfirmed = order(1L, item, "2026-12-16", 30, OrderStatus.CONFIRMED, 0, 0);
    when(mealOrderRepository.findById(1L)).thenReturn(Optional.of(todayConfirmed));
    when(mealOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    MealOrder delivered = service.deliverOrder(1L, 0);
    assertEquals(OrderStatus.DELIVERED, delivered.getStatus());
    assertEquals(68_000, delivered.getServiceFee());
    assertEquals(113_000, delivered.getVatAmount());
    assertEquals(1_531_000, delivered.getTotalAmount());
    assertEquals(LocalDate.parse("2026-12-16"), delivered.getDeliveredDate());

    // After DELIVERED, confirm and changeQuantity must return 409
    assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> service.confirmOrder(1L)).getStatus());
    assertEquals(HttpStatus.CONFLICT, assertThrows(ApiException.class, () -> service.changeQuantity(1L, 35)).getStatus());

    // Daily report
    when(mealOrderRepository.findByDeliveryDateAndStatusOrderByIdAsc(LocalDate.parse("2026-12-16"), OrderStatus.DELIVERED))
        .thenReturn(List.of(delivered));
    when(menuItemRepository.findAllByOrderByIdAsc()).thenReturn(List.of(item));

    DailyReportResponse report = service.getDailyReport("2026-12-16");
    assertEquals(1, report.getDeliveredOrders());
    assertEquals(30, report.getDeliveredBoxes());
    assertEquals(60, report.getTotalDailyLimit());
    assertEquals(50, report.getFillRatePercent());
    assertEquals(1_531_000, report.getTotalRevenue());
  }
}
