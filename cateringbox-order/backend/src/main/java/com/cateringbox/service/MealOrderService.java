package com.cateringbox.service;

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
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MealOrderService {
  public static final int MIN_ORDER_QUANTITY = 5;
  public static final int MAX_MODIFY_COUNT = 2;
  public static final int MAX_ADDED_BOXES = 30;
  public static final int FULL_PRICE_ADDED_BOXES = 10;
  public static final int MAX_SERVICE_FEE = 150_000;
  public static final int LATE_FEE_WAIVER_MINUTES = 30;
  private static final List<OrderStatus> HOLDING_STATUSES =
      List.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.DELIVERED);

  private final MealOrderRepository mealOrderRepository;
  private final MenuItemRepository menuItemRepository;
  private final QuantityChangeLogRepository quantityChangeLogRepository;
  private final String configuredToday;

  public MealOrderService(
      MealOrderRepository mealOrderRepository,
      MenuItemRepository menuItemRepository,
      QuantityChangeLogRepository quantityChangeLogRepository,
      @Value("${cateringbox.today:2026-12-16}") String configuredToday) {
    this.mealOrderRepository = mealOrderRepository;
    this.menuItemRepository = menuItemRepository;
    this.quantityChangeLogRepository = quantityChangeLogRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<MenuItem> listMenuItems() {
    return menuItemRepository.findAllByOrderByIdAsc();
  }

  public List<MealOrder> listOrders(String statusFilter, String dateFilter) {
    OrderStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = OrderStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    LocalDate date = null;
    if (dateFilter != null && !dateFilter.isEmpty()) {
      date = parseStrictDate(dateFilter, "date");
    }

    List<MealOrder> orders =
        date != null
            ? mealOrderRepository.findByDeliveryDateOrderByIdAsc(date)
            : mealOrderRepository.findAllByOrderByIdAsc();

    if (status != null) {
      final OrderStatus targetStatus = status;
      orders = orders.stream().filter(o -> o.getStatus() == targetStatus).toList();
    }
    return orders;
  }

  private MealOrder findOrder(Long orderId) {
    return mealOrderRepository.findById(orderId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
  }

  private int remainingBoxes(MenuItem menuItem, LocalDate deliveryDate) {
    int usedBoxes =
        mealOrderRepository
            .findByMenuItemIdAndDeliveryDateAndStatusIn(menuItem.getId(), deliveryDate, HOLDING_STATUSES)
            .stream()
            .mapToInt(MealOrder::getQuantity)
            .sum();
    return Math.max(0, menuItem.getDailyLimit() - usedBoxes);
  }

  public MealOrder createOrder(CreateOrderRequest request) {
    if (request == null || request.getCompanyName() == null || request.getCompanyName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "companyName is required");
    }
    if (request.getMenuItemId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "menuItemId is required");
    }
    MenuItem menuItem = menuItemRepository.findById(request.getMenuItemId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));
    LocalDate deliveryDate = parseStrictDate(request.getDeliveryDate(), "deliveryDate");
    if (!deliveryDate.isAfter(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "deliveryDate must be after today");
    }
    Integer quantity = request.getQuantity();
    if (quantity == null || quantity < MIN_ORDER_QUANTITY) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "quantity must be a whole number >= 5");
    }
    int remaining = remainingBoxes(menuItem, deliveryDate);
    if (quantity > remaining) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Not enough boxes remaining for this menu item on " + deliveryDate + " (remaining: " + remaining + ")");
    }

    MealOrder order = new MealOrder();
    order.setMenuItem(menuItem);
    order.setCompanyName(request.getCompanyName().trim());
    order.setDeliveryDate(deliveryDate);
    order.setQuantity(quantity);
    order.setUnitPrice(menuItem.getUnitPrice());
    order.setBaseAmount(quantity * menuItem.getUnitPrice());
    order.setStatus(OrderStatus.PENDING);
    return mealOrderRepository.save(order);
  }

  public MealOrder confirmOrder(Long orderId) {
    MealOrder order = findOrder(orderId);
    if (order.getStatus() != OrderStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING orders can be confirmed");
    }
    if (order.getDeliveryDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot confirm an order whose delivery date has passed");
    }
    order.setStatus(OrderStatus.CONFIRMED);
    return mealOrderRepository.save(order);
  }

  public static int calculateAddedFee(int unitPrice, int addedBoxes) {
    int fullPriceBoxes = Math.min(addedBoxes, FULL_PRICE_ADDED_BOXES);
    int discountedBoxes = Math.max(addedBoxes - FULL_PRICE_ADDED_BOXES, 0);
    long discountedFee = ((long) unitPrice * 9 * discountedBoxes + 5) / 10;
    return fullPriceBoxes * unitPrice + (int) discountedFee;
  }

  public Map<String, Object> getOrderDetail(Long orderId) {
    MealOrder order = findOrder(orderId);
    List<QuantityChangeLog> history = quantityChangeLogRepository.findByOrderIdOrderByIdAsc(orderId);
    return Map.of("order", order, "history", history);
  }

  public List<QuantityChangeLog> getOrderHistory(Long orderId) {
    findOrder(orderId);
    return quantityChangeLogRepository.findByOrderIdOrderByIdAsc(orderId);
  }

  @Transactional
  public Map<String, Object> changeQuantity(Long orderId, Integer newQuantity) {
    MealOrder order = findOrder(orderId);
    if (newQuantity == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newQuantity is required");
    }
    if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING or CONFIRMED orders can increase quantity");
    }
    int oldQuantity = order.getQuantity();
    if (newQuantity <= oldQuantity) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newQuantity must be greater than current quantity");
    }
    int addedBoxes = newQuantity - oldQuantity;
    if (addedBoxes > MAX_ADDED_BOXES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Each increase can add at most 30 boxes");
    }

    LocalDate today = getToday();
    if (!order.getDeliveryDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot increase quantity on or after the delivery date");
    }
    if (order.getDeliveryDate().equals(today.plusDays(1))) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Cannot increase quantity after kitchen cutoff (delivery tomorrow)");
    }
    if (order.getModifyCount() >= MAX_MODIFY_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum quantity increases (2) already reached");
    }
    int remaining = remainingBoxes(order.getMenuItem(), order.getDeliveryDate());
    if (addedBoxes > remaining) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Not enough boxes remaining for this menu item on "
              + order.getDeliveryDate()
              + " (remaining: "
              + remaining
              + ")");
    }

    int fee = calculateAddedFee(order.getUnitPrice(), addedBoxes);
    order.setQuantity(newQuantity);
    order.setModifyCount(order.getModifyCount() + 1);
    order.setAddedAmount(order.getAddedAmount() + fee);
    MealOrder saved = mealOrderRepository.save(order);

    QuantityChangeLog log = new QuantityChangeLog();
    log.setOrderId(orderId);
    log.setOldQuantity(oldQuantity);
    log.setNewQuantity(newQuantity);
    log.setAddedBoxes(addedBoxes);
    log.setFee(fee);
    log.setChangedDate(today);
    quantityChangeLogRepository.save(log);

    List<QuantityChangeLog> history = quantityChangeLogRepository.findByOrderIdOrderByIdAsc(orderId);
    return Map.of("order", saved, "fee", fee, "history", history);
  }

  public static int calculateServiceFee(int subtotal, int lateMinutes) {
    if (lateMinutes >= LATE_FEE_WAIVER_MINUTES) {
      return 0;
    }
    long rawRoundedUp = ((subtotal + 19_999L) / 20_000L) * 1_000L;
    return (int) Math.min(rawRoundedUp, MAX_SERVICE_FEE);
  }

  public static int calculateVatAmount(int subtotal, int serviceFee) {
    long taxable = (long) subtotal + serviceFee;
    return (int) (((taxable * 8L + 50_000L) / 100_000L) * 1_000L);
  }

  public static int calculateFillRatePercent(int deliveredBoxes, int totalDailyLimit) {
    if (totalDailyLimit <= 0) {
      return 0;
    }
    return (int) (((long) deliveredBoxes * 200L + totalDailyLimit) / (2L * totalDailyLimit));
  }

  @Transactional
  public MealOrder deliverOrder(Long orderId, Integer lateMinutesInput) {
    MealOrder order = findOrder(orderId);
    int lateMinutes = lateMinutesInput == null ? 0 : lateMinutesInput;
    if (lateMinutes < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "lateMinutes must be an integer >= 0");
    }
    if (order.getStatus() != OrderStatus.CONFIRMED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only CONFIRMED orders can be delivered");
    }
    LocalDate today = getToday();
    if (!order.getDeliveryDate().equals(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Orders can only be delivered on their delivery date");
    }

    int subtotal = order.getBaseAmount() + order.getAddedAmount();
    int serviceFee = calculateServiceFee(subtotal, lateMinutes);
    int vatAmount = calculateVatAmount(subtotal, serviceFee);
    int totalAmount = subtotal + serviceFee + vatAmount;

    order.setLateMinutes(lateMinutes);
    order.setServiceFee(serviceFee);
    order.setVatAmount(vatAmount);
    order.setTotalAmount(totalAmount);
    order.setStatus(OrderStatus.DELIVERED);
    order.setDeliveredDate(today);
    return mealOrderRepository.save(order);
  }

  public DailyReportResponse getDailyReport(String dateParam) {
    if (dateParam == null || dateParam.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "date query parameter is required");
    }
    LocalDate date = parseStrictDate(dateParam, "date");

    List<MealOrder> delivered =
        mealOrderRepository.findByDeliveryDateAndStatusOrderByIdAsc(date, OrderStatus.DELIVERED);
    int deliveredOrders = delivered.size();
    int deliveredBoxes = delivered.stream().mapToInt(MealOrder::getQuantity).sum();
    int totalRevenue = delivered.stream().mapToInt(MealOrder::getTotalAmount).sum();
    int totalDailyLimit =
        menuItemRepository.findAllByOrderByIdAsc().stream().mapToInt(MenuItem::getDailyLimit).sum();
    int fillRatePercent = calculateFillRatePercent(deliveredBoxes, totalDailyLimit);

    return new DailyReportResponse(
        date.toString(),
        deliveredOrders,
        deliveredBoxes,
        totalDailyLimit,
        fillRatePercent,
        totalRevenue);
  }
}
