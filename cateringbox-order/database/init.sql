-- Reset the whole database (also removes tables you created yourself), then reload sample data.
-- Stop the backend before running this file, start it again afterwards.
DROP DATABASE IF EXISTS cateringbox_db;
CREATE DATABASE cateringbox_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE cateringbox_db;

CREATE TABLE menu_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  unit_price INT NOT NULL,
  daily_limit INT NOT NULL
);

CREATE TABLE meal_orders (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  menu_item_id BIGINT NOT NULL,
  company_name VARCHAR(100) NOT NULL,
  delivery_date DATE NOT NULL,
  quantity INT NOT NULL,
  unit_price INT NOT NULL,
  base_amount INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  modify_count INT NOT NULL DEFAULT 0,
  added_amount INT NOT NULL DEFAULT 0,
  late_minutes INT NOT NULL DEFAULT 0,
  service_fee INT NOT NULL DEFAULT 0,
  vat_amount INT NOT NULL DEFAULT 0,
  total_amount INT NOT NULL DEFAULT 0,
  delivered_date DATE NULL,
  CONSTRAINT fk_meal_orders_menu_item FOREIGN KEY (menu_item_id) REFERENCES menu_items(id)
);

-- Default system date (CATERINGBOX_TODAY): 2026-12-16

INSERT INTO menu_items (id, name, unit_price, daily_limit) VALUES
  (1, 'Com ga xoi mo', 45000, 60),
  (2, 'Com suon nuong', 50000, 50),
  (3, 'Bun bo Hue', 55000, 40),
  (4, 'Com chay thap cam', 40000, 30),
  (5, 'Mi Quang tom thit', 48000, 40),
  (6, 'Com ca kho to', 52000, 30);

INSERT INTO meal_orders (id, menu_item_id, company_name, delivery_date, quantity, unit_price, base_amount, status, modify_count, added_amount, late_minutes, service_fee, vat_amount, total_amount, delivered_date) VALUES
  ( 1, 1, 'Cong ty An Phat', '2026-12-16', 30, 45000, 1350000, 'CONFIRMED', 0, 0, 0, 0, 0, 0, NULL),
  ( 2, 2, 'Cong ty Minh Long', '2026-12-16', 20, 50000, 1000000, 'PENDING', 0, 0, 0, 0, 0, 0, NULL),
  ( 3, 3, 'Cong ty Sao Viet', '2026-12-17', 25, 55000, 1375000, 'CONFIRMED', 0, 0, 0, 0, 0, 0, NULL),
  ( 4, 4, 'Cong ty Hoa Binh', '2026-12-19', 25, 40000, 1000000, 'PENDING', 0, 0, 0, 0, 0, 0, NULL),
  ( 5, 1, 'Cong ty Tan Tien', '2026-12-18', 40, 45000, 1800000, 'PENDING', 0, 0, 0, 0, 0, 0, NULL),
  ( 6, 1, 'Cong ty Dai Duong', '2026-12-18', 15, 45000, 675000, 'CONFIRMED', 0, 0, 0, 0, 0, 0, NULL),
  ( 7, 5, 'Cong ty Nam Son', '2026-12-18', 20, 48000, 960000, 'PENDING', 0, 0, 0, 0, 0, 0, NULL),
  ( 8, 2, 'Cong ty Bac Ha', '2026-12-18', 12, 50000, 600000, 'CANCELLED', 0, 0, 0, 0, 0, 0, NULL),
  ( 9, 6, 'Cong ty Kim Long', '2026-12-20', 18, 52000, 520000, 'PENDING', 2, 416000, 0, 0, 0, 0, NULL),
  (10, 3, 'Cong ty Thanh Cong', '2026-12-21', 20, 55000, 1100000, 'CONFIRMED', 0, 0, 0, 0, 0, 0, NULL),
  (11, 5, 'Cong ty Viet Tin', '2026-12-14', 25, 48000, 1200000, 'DELIVERED', 0, 0, 0, 60000, 101000, 1361000, '2026-12-14'),
  (12, 1, 'Cong ty Hai Au', '2026-12-15', 35, 45000, 1575000, 'DELIVERED', 0, 0, 0, 79000, 132000, 1786000, '2026-12-15'),
  (13, 2, 'Cong ty Phu Gia', '2026-12-15', 28, 50000, 1400000, 'DELIVERED', 0, 0, 40, 0, 112000, 1512000, '2026-12-15'),
  (14, 3, 'Cong ty Long Hai', '2026-12-15', 22, 55000, 550000, 'DELIVERED', 1, 649000, 10, 60000, 101000, 1360000, '2026-12-15'),
  (15, 6, 'Cong ty Song Hong', '2026-12-15', 10, 52000, 520000, 'CANCELLED', 0, 0, 0, 0, 0, 0, NULL),
  (16, 4, 'Cong ty Binh Minh', '2026-12-15', 15, 40000, 600000, 'DELIVERED', 0, 0, 0, 30000, 50000, 680000, '2026-12-15'),
  (17, 5, 'Cong ty Quang Trung', '2026-12-22', 30, 48000, 1440000, 'PENDING', 0, 0, 0, 0, 0, 0, NULL),
  (18, 2, 'Cong ty Thai Son', '2026-12-19', 45, 50000, 2250000, 'CONFIRMED', 0, 0, 0, 0, 0, 0, NULL),
  (19, 6, 'Cong ty Gia Huy', '2026-12-16', 12, 52000, 624000, 'CANCELLED', 0, 0, 0, 0, 0, 0, NULL),
  (20, 3, 'Cong ty Duc Thanh', '2026-12-16', 20, 55000, 1100000, 'CONFIRMED', 0, 0, 0, 0, 0, 0, NULL),
  (21, 4, 'Cong ty Hong Phat', '2026-12-23', 10, 40000, 400000, 'PENDING', 0, 0, 0, 0, 0, 0, NULL),
  (22, 1, 'Cong ty Vinh Phat', '2026-12-13', 30, 45000, 1350000, 'DELIVERED', 0, 0, 0, 68000, 113000, 1531000, '2026-12-13');
