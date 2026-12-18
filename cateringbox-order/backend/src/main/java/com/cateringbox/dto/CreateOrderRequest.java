package com.cateringbox.dto;

public class CreateOrderRequest {
  private Long menuItemId;
  private String companyName;
  private String deliveryDate;
  private Integer quantity;

  public Long getMenuItemId() { return menuItemId; }
  public void setMenuItemId(Long menuItemId) { this.menuItemId = menuItemId; }

  public String getCompanyName() { return companyName; }
  public void setCompanyName(String companyName) { this.companyName = companyName; }

  public String getDeliveryDate() { return deliveryDate; }
  public void setDeliveryDate(String deliveryDate) { this.deliveryDate = deliveryDate; }

  public Integer getQuantity() { return quantity; }
  public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
