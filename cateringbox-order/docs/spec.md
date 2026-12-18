# Functional & Technical Specification – CateringBox Order Management

## 1. System Baseline
- System date `TODAY` is loaded from `CATERINGBOX_TODAY` (`2026-12-16`).
- Holding statuses: `PENDING`, `CONFIRMED`, `DELIVERED`. (`CANCELLED` does NOT hold quota.)
- Remaining boxes for `(menuItem, deliveryDate)`:
  `remaining = max(0, menuItem.dailyLimit - sum(quantity of holding orders for menuItem on deliveryDate))`.
- Error format: `{ "error": "..." }` with status `400`, `404`, or `409`.

---

## 2. Feature 4.1 – Fix Order Creation, Filter by Delivery Date, Confirm Order

### 2.1. Fix `POST /api/orders`
- Preserve all existing checks: `companyName` non-blank (`400`), `menuItemId` present (`400`) and exists (`404`), `deliveryDate` valid `YYYY-MM-DD` and `> TODAY` (`400`), `quantity >= 5` (`400`).
- **New check**: Compute `remainingBoxes(menuItem, deliveryDate)`.
  - If `quantity > remaining` → `409 Conflict`.
  - If `quantity == remaining` → allowed (`201 Created`).

### 2.2. Filter by Delivery Date `GET /api/orders`
- Query parameters: `status` (optional), `date` (optional, `YYYY-MM-DD`).
- If `date` is provided and invalid (e.g. `2026-13-01`, `2026-02-30`, `abc`) → `400 Bad Request`.
- If `status` is provided and invalid → `400 Bad Request`.
- Both `date` and `status` MUST compose together (logical AND), sorted by `id ASC`.
- **Frontend**: Add a `<input type="date">` filter (plus a clear button) next to the status dropdown.

### 2.3. Confirm Order `POST /api/orders/{id}/confirm`
- Order not found → `404 Not Found`.
- `order.status != PENDING` → `409 Conflict`.
- `order.deliveryDate < TODAY` → `409 Conflict`. (`deliveryDate == TODAY` IS allowed.)
- On success: set `status = CONFIRMED`, persist, return `200 OK` `{ "order": ... }`.
- **Frontend**: Show a "Xác nhận" button on `PENDING` rows.

---

## 3. Feature 4.2 – Increase Quantity with Fee & Persistent History

### 3.1. Database Table `quantity_change_logs`
Managed by JPA entity `QuantityChangeLog` (auto-created via `ddl-auto=update`):
- `id` `BIGINT AUTO_INCREMENT PRIMARY KEY`
- `order_id` `BIGINT NOT NULL`
- `old_quantity` `INT NOT NULL`
- `new_quantity` `INT NOT NULL`
- `added_boxes` `INT NOT NULL`
- `fee` `INT NOT NULL`
- `changed_date` `DATE NOT NULL` (stores `TODAY`)

### 3.2. Endpoints
- `POST /api/orders/{id}/quantity` — Request body `{ "newQuantity": <int> }`
- `GET /api/orders/{id}` — Returns `{ "order": ..., "history": [...] }` (`404` if order not found)
- `GET /api/orders/{id}/history` — Returns `{ "history": [...] }` (`404` if order not found)

### 3.3. Validation & Business Rules
1. Order not found → `404 Not Found`.
2. Status not in `{ PENDING, CONFIRMED }` → `409 Conflict`.
3. `newQuantity` missing/null, or `newQuantity <= order.quantity`, or `addedBoxes = newQuantity - order.quantity > 30` → `400 Bad Request`.
4. `order.deliveryDate <= TODAY` → `409 Conflict`.
5. `order.deliveryDate == TODAY + 1` (after kitchen cutoff) → `409 Conflict` (see Section 5 below).
6. `order.modifyCount >= 2` → `409 Conflict`.
7. `addedBoxes > remainingBoxes(order.menuItem, order.deliveryDate)` → `409 Conflict` (order remains unchanged). `addedBoxes == remainingBoxes` IS allowed.

### 3.4. Fee Calculation (per modification, using `order.unitPrice`)
- Added boxes 1..10: `100%` of `unitPrice`.
- Added boxes 11+: `90%` of `unitPrice`.
- Formula: `fee = min(addedBoxes, 10) * unitPrice + ((long) unitPrice * 9 * max(addedBoxes - 10, 0) + 5) / 10`.
- On success (`@Transactional`):
  - `order.quantity = newQuantity`
  - `order.modifyCount += 1`
  - `order.addedAmount += fee`
  - Insert `QuantityChangeLog(orderId, oldQuantity, newQuantity, addedBoxes, fee, TODAY)`
  - Return `200 OK` `{ "order": savedOrder, "fee": fee, "history": historyList }`.
- **Frontend**: "Tăng suất" button + inline/modal input for `newQuantity`, and "Lịch sử" button/panel fetching persisted history from MySQL.

---

## 4. Feature 4.3 – Deliver Order, Service Fee, VAT & Daily Report

### 4.1. Deliver Order `POST /api/orders/{id}/deliver`
- Optional request body `{ "lateMinutes": <int> }` (defaults to `0` if omitted or null).
- Validation:
  1. Order not found → `404 Not Found`.
  2. `order.status != CONFIRMED` → `409 Conflict`.
  3. `!order.deliveryDate.equals(TODAY)` → `409 Conflict`.
  4. `lateMinutes < 0` or non-integer JSON → `400 Bad Request`.
- Pricing rules (integer VND):
  - `subtotal = order.baseAmount + order.addedAmount`
  - `serviceFee`:
    - If `lateMinutes >= 30` → `0`
    - Else (`0 <= lateMinutes <= 29`) → `5%` of `subtotal`, rounded **UP** to nearest 1,000, capped at `150,000`.
  - `vatAmount`: `8%` of `(subtotal + serviceFee)`, rounded to **nearest** 1,000 (half-up: remainder `>= 500` rounds up).
  - `totalAmount = subtotal + serviceFee + vatAmount`.
- Persist `lateMinutes`, `serviceFee`, `vatAmount`, `totalAmount`, `status = DELIVERED`, `deliveredDate = TODAY`.
- Return `200 OK` `{ "order": savedOrder }`.
- After `DELIVERED`, both `confirm` and `quantity` return `409 Conflict`.
- **Frontend**: "Giao đơn" action on `CONFIRMED` orders (for today) with `lateMinutes` input (default 0), displaying `serviceFee`, `vatAmount`, `totalAmount` in the table.

### 4.2. Daily Report `GET /api/reports/daily?date=YYYY-MM-DD`
- `date` is required and must be a valid `YYYY-MM-DD` date; missing or invalid → `400 Bad Request`.
- Aggregates only orders where `status == DELIVERED` and `deliveryDate == date`:
  - `date`: requested date string
  - `deliveredOrders`: count of delivered orders
  - `deliveredBoxes`: sum of `quantity`
  - `totalDailyLimit`: sum of `dailyLimit` across all `menu_items`
  - `fillRatePercent`: `deliveredBoxes * 100 / totalDailyLimit`, half-up to nearest integer (`0` if `totalDailyLimit == 0`)
  - `totalRevenue`: sum of `totalAmount`
- **Frontend**: Daily Report card with date picker, "Xem báo cáo" button, displaying all metrics clearly.

---

## 5. Self-Decided Business Rule (Mục 4.3 – Tăng suất sau giờ chốt bếp)

- **Câu hỏi (Question):** Hệ thống cần xử lý thế nào khi khách hàng yêu cầu tăng số suất cho đơn hàng có ngày giao là **ngày mai** (`deliveryDate == TODAY + 1`), tức là đã qua giờ chốt bếp (15:00 ngày trước ngày giao)?
- **Quyết định (Decision):** **Không cho phép tăng số suất** cho đơn giao ngày mai (`deliveryDate == TODAY + 1`). API `POST /api/orders/{id}/quantity` trả về HTTP **`409 Conflict`** với thông báo `{ "error": "Cannot increase quantity after kitchen cutoff (delivery tomorrow)" }`, giữ nguyên trạng thái và số suất của đơn hàng.
- **Lý do (Rationale):** Bếp ăn công nghiệp chốt nguyên liệu, nhân công và kế hoạch chế biến cho ngày giao D vào lúc 15:00 ngày D−1. Vì hệ thống chỉ lưu ngày (không lưu giờ), mọi đơn giao ngày mai (`TODAY + 1`) được quy ước là đã qua giờ chốt bếp. Chặn tăng suất giúp tránh thiếu hụt nguyên liệu, trễ giờ giao hàng loạt và đảm bảo công bằng giữa các đơn đã chốt; khách vẫn có thể tạo đơn mới nếu bếp còn suất trống theo mục 4.1.
- **Ca kiểm (Test Case):**
  - Với `TODAY = 2026-12-16` và dữ liệu mẫu `init.sql`, đơn `#3` (`Cong ty Sao Viet`, món #3, `deliveryDate = 2026-12-17 = TODAY + 1`, `quantity = 25`, `status = CONFIRMED`).
  - Gọi `POST /api/orders/3/quantity` với body `{"newQuantity": 30}`.
  - Kết quả mong đợi: HTTP `409 Conflict`, body `{"error": "Cannot increase quantity after kitchen cutoff (delivery tomorrow)"}`, và đơn `#3` vẫn giữ nguyên `quantity = 25`, `modifyCount = 0`, `addedAmount = 0`.

---

## 6. Edge Cases (Trường hợp biên)
1. **Quota boundary (Create & Increase):** Creating or increasing an order by *exactly* `remainingBoxes` succeeds (`201`/`200`); exceeding by 1 box returns `409` and leaves DB unchanged.
2. **Cancelled orders & quota:** `CANCELLED` orders (e.g. `#8`, `#15`, `#19`) do NOT reduce `remainingBoxes`.
3. **Date boundaries:**
   - Create order: `deliveryDate == TODAY` → `400` (must be strictly after `TODAY`).
   - Confirm order: `deliveryDate == TODAY` → `200` (allowed); `deliveryDate < TODAY` → `409`.
   - Increase quantity: `deliveryDate <= TODAY` → `409`; `deliveryDate == TODAY + 1` → `409` (cutoff rule); `deliveryDate >= TODAY + 2` → allowed.
   - Deliver order: `deliveryDate == TODAY` → `200`; `deliveryDate < TODAY` or `deliveryDate > TODAY` → `409`.
4. **Quantity increase boundaries:**
   - `addedBoxes == 10` → 100% unit price for all 10 boxes.
   - `addedBoxes == 11` → 10 boxes at 100% + 1 box at 90%.
   - `addedBoxes == 30` → allowed; `addedBoxes == 31` → `400`.
   - `modifyCount == 2` (e.g. order `#9`) → 3rd increase returns `409`.
5. **Delivery fee & VAT boundaries:**
   - `lateMinutes == 29` → service fee IS still charged.
   - `lateMinutes == 30` → service fee is `0`.
   - `lateMinutes == -1` or non-numeric → `400`.
   - `lateMinutes` omitted or empty body → defaults to `0`.
   - Service fee ceiling: `subtotal = 3,200,000` (5% = 160,000) → capped at `150,000`.
   - Service fee rounding UP: `subtotal = 1,224,000` (5% = 61,200) → `62,000` (NOT `61,000`).
   - VAT half-up: remainder `500` rounds UP to next 1,000; remainder `440` rounds DOWN.
6. **Report boundaries:**
   - Date with 0 delivered orders → `deliveredOrders: 0, deliveredBoxes: 0, fillRatePercent: 0, totalRevenue: 0` (HTTP `200`).
   - Fill rate `.5` (e.g. 90/240 = 37.5%) → rounds UP to `38`.
   - Missing or invalid `date` parameter → `400`.
7. **Post-delivery immutability:** Once `DELIVERED`, both `confirm` and `quantity` return `409`.

---

## 7. Out of Scope (Phạm vi không làm)
- User authentication, authorization, or role-based access control.
- Cancelling or deleting orders, or decreasing order quantity.
- Creating, editing, or deleting menu items.
- Modifying `database/init.sql`, `sample-agent.diff`, or changing `CATERINGBOX_TODAY` from `2026-12-16`.
- Multi-currency support, pagination, or external notification/email integrations.
