package com.cateringbox.controller;

import com.cateringbox.model.MenuItem;
import com.cateringbox.service.MealOrderService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menu-items")
public class MenuItemController {
  private final MealOrderService mealOrderService;

  public MenuItemController(MealOrderService mealOrderService) {
    this.mealOrderService = mealOrderService;
  }

  @GetMapping
  public Map<String, List<MenuItem>> listMenuItems() {
    return Map.of("menuItems", mealOrderService.listMenuItems());
  }
}
