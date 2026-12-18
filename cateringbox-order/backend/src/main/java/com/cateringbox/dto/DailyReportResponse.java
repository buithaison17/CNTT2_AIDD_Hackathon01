package com.cateringbox.dto;

public class DailyReportResponse {
  private final String date;
  private final int deliveredOrders;
  private final int deliveredBoxes;
  private final int totalDailyLimit;
  private final int fillRatePercent;
  private final int totalRevenue;

  public DailyReportResponse(
      String date,
      int deliveredOrders,
      int deliveredBoxes,
      int totalDailyLimit,
      int fillRatePercent,
      int totalRevenue) {
    this.date = date;
    this.deliveredOrders = deliveredOrders;
    this.deliveredBoxes = deliveredBoxes;
    this.totalDailyLimit = totalDailyLimit;
    this.fillRatePercent = fillRatePercent;
    this.totalRevenue = totalRevenue;
  }

  public String getDate() { return date; }
  public int getDeliveredOrders() { return deliveredOrders; }
  public int getDeliveredBoxes() { return deliveredBoxes; }
  public int getTotalDailyLimit() { return totalDailyLimit; }
  public int getFillRatePercent() { return fillRatePercent; }
  public int getTotalRevenue() { return totalRevenue; }
}
