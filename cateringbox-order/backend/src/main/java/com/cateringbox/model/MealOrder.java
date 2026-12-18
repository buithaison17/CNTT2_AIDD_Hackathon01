package com.cateringbox.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "meal_orders")
public class MealOrder {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.EAGER, optional = false)
  @JoinColumn(name = "menu_item_id", nullable = false)
  private MenuItem menuItem;

  @Column(name = "company_name", nullable = false, length = 100)
  private String companyName;

  @Column(name = "delivery_date", nullable = false)
  private LocalDate deliveryDate;

  @Column(nullable = false)
  private int quantity;

  @Column(name = "unit_price", nullable = false)
  private int unitPrice;

  @Column(name = "base_amount", nullable = false)
  private int baseAmount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private OrderStatus status = OrderStatus.PENDING;

  @Column(name = "modify_count", nullable = false)
  private int modifyCount = 0;

  @Column(name = "added_amount", nullable = false)
  private int addedAmount = 0;

  @Column(name = "late_minutes", nullable = false)
  private int lateMinutes = 0;

  @Column(name = "service_fee", nullable = false)
  private int serviceFee = 0;

  @Column(name = "vat_amount", nullable = false)
  private int vatAmount = 0;

  @Column(name = "total_amount", nullable = false)
  private int totalAmount = 0;

  @Column(name = "delivered_date")
  private LocalDate deliveredDate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public MenuItem getMenuItem() { return menuItem; }
  public void setMenuItem(MenuItem menuItem) { this.menuItem = menuItem; }

  public String getCompanyName() { return companyName; }
  public void setCompanyName(String companyName) { this.companyName = companyName; }

  public LocalDate getDeliveryDate() { return deliveryDate; }
  public void setDeliveryDate(LocalDate deliveryDate) { this.deliveryDate = deliveryDate; }

  public int getQuantity() { return quantity; }
  public void setQuantity(int quantity) { this.quantity = quantity; }

  public int getUnitPrice() { return unitPrice; }
  public void setUnitPrice(int unitPrice) { this.unitPrice = unitPrice; }

  public int getBaseAmount() { return baseAmount; }
  public void setBaseAmount(int baseAmount) { this.baseAmount = baseAmount; }

  public OrderStatus getStatus() { return status; }
  public void setStatus(OrderStatus status) { this.status = status; }

  public int getModifyCount() { return modifyCount; }
  public void setModifyCount(int modifyCount) { this.modifyCount = modifyCount; }

  public int getAddedAmount() { return addedAmount; }
  public void setAddedAmount(int addedAmount) { this.addedAmount = addedAmount; }

  public int getLateMinutes() { return lateMinutes; }
  public void setLateMinutes(int lateMinutes) { this.lateMinutes = lateMinutes; }

  public int getServiceFee() { return serviceFee; }
  public void setServiceFee(int serviceFee) { this.serviceFee = serviceFee; }

  public int getVatAmount() { return vatAmount; }
  public void setVatAmount(int vatAmount) { this.vatAmount = vatAmount; }

  public int getTotalAmount() { return totalAmount; }
  public void setTotalAmount(int totalAmount) { this.totalAmount = totalAmount; }

  public LocalDate getDeliveredDate() { return deliveredDate; }
  public void setDeliveredDate(LocalDate deliveredDate) { this.deliveredDate = deliveredDate; }
}
