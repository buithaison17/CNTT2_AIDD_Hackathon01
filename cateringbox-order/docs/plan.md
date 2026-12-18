# Implementation Plan – CateringBox Order Management

Each step is small, self-contained, committed to Git, and verified before moving to the next step.

## Step 1: Project Setup & Pre-Work Documentation
- **Goal**: Establish clean Git baseline (untouched starter-kit), write `AGENTS.md`, `docs/spec.md` (including edge cases, out-of-scope, and kitchen cutoff decision), and `docs/plan.md`.
- **Files**: `cateringbox-order/AGENTS.md`, `cateringbox-order/docs/spec.md`, `cateringbox-order/docs/plan.md`.
- **Verification**:
  - `git log --oneline` shows initial starter-kit commit first.
  - All 3 preparation documents exist and cover every rubric item in Section 4.5.

## Step 2: Implement Feature 4.1 (Fix Create Order, Date Filter, Confirm Order)
- **Goal**: Fix quota check in `createOrder`, add `date` filter composable with `status` in `listOrders`, add `POST /api/orders/{id}/confirm`, and update React UI with date filter + Confirm button.
- **Files**:
  - Backend: `MealOrderRepository.java`, `MealOrderService.java`, `MealOrderController.java`
  - Frontend: `ordersApi.js`, `App.jsx`, `styles.css`
- **Verification**:
  - `POST /api/orders` exceeding remaining boxes (menu #4, `2026-12-19`, 10 boxes) → `409`.
  - `POST /api/orders` equal to remaining boxes (menu #4, `2026-12-19`, 5 boxes) → `201`.
  - `GET /api/orders?date=2026-12-18` → `#5, #6, #7, #8`; `&status=PENDING` → `#5, #7`; `date=2026-13-01` → `400`.
  - `POST /api/orders/2/confirm` (`deliveryDate == TODAY`) → `200` `CONFIRMED`; non-PENDING → `409`; not found → `404`.
  - UI date filter and "Xác nhận" button work and persist on reload.

## Step 3: Implement Feature 4.2 (Increase Quantity with Fee & MySQL History)
- **Goal**: Add `QuantityChangeLog` entity + repository, `ChangeQuantityRequest` DTO, `POST /api/orders/{id}/quantity`, `GET /api/orders/{id}` and `GET /api/orders/{id}/history`, plus UI controls for increasing quantity and viewing persisted history.
- **Files**:
  - Backend: `QuantityChangeLog.java`, `QuantityChangeLogRepository.java`, `ChangeQuantityRequest.java`, `MealOrderService.java`, `MealOrderController.java`
  - Frontend: `ordersApi.js`, `App.jsx`, `styles.css`
- **Verification**:
  - Increase by 1–10 boxes (100% unitPrice) and 11+ boxes (10 at 100%, rest at 90%) return exact `fee` and `history`.
  - Exceeding remaining boxes → `409` (order unchanged); equal to remaining boxes → `200`.
  - 3rd modification (e.g. `#9`) → `409`; `DELIVERED`/`CANCELLED` → `409`; `deliveryDate <= TODAY` → `409`; `newQuantity <= current` or `+31` or missing → `400`; not found → `404`.
  - History persists in MySQL `quantity_change_logs` and displays in UI after page reload.

## Step 4: Implement Feature 4.3 (Deliver Order, Kitchen Cutoff Rule, Daily Report)
- **Goal**: Add `DeliverOrderRequest` DTO, `DailyReportResponse` DTO, `POST /api/orders/{id}/deliver`, kitchen cutoff check (`deliveryDate == TODAY + 1` → `409`) in `changeQuantity`, `GET /api/reports/daily`, and UI delivery modal/controls + daily report card.
- **Files**:
  - Backend: `DeliverOrderRequest.java`, `DailyReportResponse.java`, `ReportController.java`, `MealOrderService.java`, `MealOrderController.java`
  - Frontend: `ordersApi.js`, `App.jsx`, `styles.css`
- **Verification**:
  - Deliver `#1` on time (`lateMinutes=0`): serviceFee `68,000`, VAT `113,000`, total `1,531,000`.
  - Deliver with `lateMinutes=29` (fee charged) vs `lateMinutes=30` (fee = 0); `lateMinutes=-1` → `400`.
  - Service fee ceiling (`150,000`) verified via unit test and/or live order with subtotal `>= 3,200,000`.
  - Deliver non-CONFIRMED or wrong date → `409`; not found → `404`; confirm/increase after DELIVERED → `409`.
  - Increase quantity on `#3` (`deliveryDate = 2026-12-17 = TODAY + 1`) → `409` per cutoff rule.
  - `GET /api/reports/daily?date=2026-12-15` → 4 orders, 100 boxes, 40% fill rate, `5,338,000` revenue; invalid/missing date → `400`.
  - UI delivers orders and renders daily report cleanly.

## Step 5: Automated Tests, Full Build, Live Verification, Code Critique & Submission
- **Goal**: Add JUnit service unit tests covering all formulas/edge cases, run `.\gradlew.bat test`, run `npm run build`, reset DB with `init.sql`, execute live curl + browser UI tests, record real evidence & `sample-agent.diff` critique in `submission.md`, and verify `git status` / `git diff --stat`.
- **Files**: `backend/src/test/java/com/cateringbox/service/MealOrderServiceTest.java`, `submission.md`.
- **Verification**:
  - `.\gradlew.bat test` passes 100%.
  - `npm run build` succeeds with zero errors.
  - Live backend + MySQL (`init.sql`) + React frontend pass all 4.1–4.3 checks with zero console errors.
  - `git status` is clean, `.env` and build folders are NOT tracked.
