package com.cateringbox.model;

import jakarta.persistence.*;

@Entity
@Table(name = "menu_items")
public class MenuItem {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 100)
  private String name;

  @Column(name = "unit_price", nullable = false)
  private int unitPrice;

  @Column(name = "daily_limit", nullable = false)
  private int dailyLimit;

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public int getUnitPrice() { return unitPrice; }
  public void setUnitPrice(int unitPrice) { this.unitPrice = unitPrice; }

  public int getDailyLimit() { return dailyLimit; }
  public void setDailyLimit(int dailyLimit) { this.dailyLimit = dailyLimit; }
}
