package com.cateringbox.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "quantity_change_logs")
public class QuantityChangeLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "order_id", nullable = false)
  private Long orderId;

  @Column(name = "old_quantity", nullable = false)
  private int oldQuantity;

  @Column(name = "new_quantity", nullable = false)
  private int newQuantity;

  @Column(name = "added_boxes", nullable = false)
  private int addedBoxes;

  @Column(nullable = false)
  private int fee;

  @Column(name = "changed_date", nullable = false)
  private LocalDate changedDate;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public Long getOrderId() { return orderId; }
  public void setOrderId(Long orderId) { this.orderId = orderId; }

  public int getOldQuantity() { return oldQuantity; }
  public void setOldQuantity(int oldQuantity) { this.oldQuantity = oldQuantity; }

  public int getNewQuantity() { return newQuantity; }
  public void setNewQuantity(int newQuantity) { this.newQuantity = newQuantity; }

  public int getAddedBoxes() { return addedBoxes; }
  public void setAddedBoxes(int addedBoxes) { this.addedBoxes = addedBoxes; }

  public int getFee() { return fee; }
  public void setFee(int fee) { this.fee = fee; }

  public LocalDate getChangedDate() { return changedDate; }
  public void setChangedDate(LocalDate changedDate) { this.changedDate = changedDate; }
}
