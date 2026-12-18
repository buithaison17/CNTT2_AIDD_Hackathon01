# Project Conventions & Agent Rules (`cateringbox-order`)

## 1. Tech Stack & Runtime
- **Backend**: Java 17, Spring Boot 3.3.5, Spring Data JPA, MySQL 8, Gradle Wrapper (`backend/gradlew.bat` on Windows, `backend/gradlew` on macOS). Port `8080`.
- **Frontend**: React 18, Vite 5 (`frontend/`). Port `5173`, proxying `/api` to `http://localhost:8080`.
- **System Date**: Always read `TODAY` via `MealOrderService.getToday()` (backed by `CATERINGBOX_TODAY=2026-12-16` in `.env`). Never call `LocalDate.now()` in business logic and never change `CATERINGBOX_TODAY` in `.env`.

## 2. Naming & Code Structure (Verifiable)
- All new filenames, classes, methods, fields, database tables, and columns MUST use meaningful English names (`camelCase` in Java/JS, `snake_case` in SQL/DB columns, `PascalCase` for classes/components).
- Follow existing backend layered architecture:
  - `controller/` — HTTP routing, request/response mapping only (no business logic).
  - `service/` — All business rules, validation, fee/VAT calculations, `@Transactional` writes.
  - `repository/` — Spring Data JPA queries.
  - `model/` — JPA `@Entity` classes and enums.
  - `dto/` — Request/response DTOs.
  - `exception/` — `ApiException` + `GlobalExceptionHandler`.
- Do NOT hardcode sample IDs, menu names, company names, dates, or prices anywhere in production code. All calculations must derive dynamically from database entities.

## 3. API & Error Handling Contract (Verifiable)
- Every error response MUST use `{ "error": "<message>" }` via `ApiException` or `GlobalExceptionHandler`.
- HTTP status codes:
  - `200 OK` for successful queries and state-changing actions (`confirm`, `quantity`, `deliver`, `report`).
  - `201 Created` for `POST /api/orders`.
  - `400 Bad Request` for missing/malformed inputs, invalid dates (`YYYY-MM-DD`), invalid status filters, invalid quantities (`<= current` or `added > 30` or `< 5`), negative/non-integer `lateMinutes`, or missing/invalid report date.
  - `404 Not Found` when an order or menu item ID does not exist.
  - `409 Conflict` for business rule or state violations (exceeding remaining boxes, wrong status, past/invalid delivery date, kitchen cutoff violation, exceeding max 2 modifications).

## 4. Data Integrity & Arithmetic Rules (Verifiable)
- **Never mutate JPA managed reference entities** (e.g., NEVER call `menuItem.setDailyLimit(...)` when computing remaining boxes).
- **Holding statuses**: Only `PENDING`, `CONFIRMED`, and `DELIVERED` hold daily quota. `CANCELLED` orders do NOT hold quota. Remaining boxes must never be negative (`Math.max(0, dailyLimit - usedBoxes)`).
- **Integer VND arithmetic**: All monetary amounts are integer VND (`int`). Use exact integer/`long` formulas for rounding to avoid IEEE-754 floating-point drift:
  - Added quantity fee (11th+ box at 90%): `((long) unitPrice * 9 * discountedBoxes + 5) / 10`.
  - Service fee (5% rounded UP to 1,000, cap 150,000; 0 if `lateMinutes >= 30`): `Math.min(((subtotal + 19_999L) / 20_000L) * 1_000L, 150_000L)`.
  - VAT (8% of `subtotal + serviceFee`, half-up to nearest 1,000): `(((long)(subtotal + serviceFee) * 8 + 50_000L) / 100_000L) * 1_000L`.
  - Fill rate % (`deliveredBoxes * 100 / totalDailyLimit`, half-up to nearest integer): `(int) (((long) deliveredBoxes * 200 + totalDailyLimit) / (2L * totalDailyLimit))`.
- **Database schema**: Do NOT modify `database/init.sql`. Rely on `spring.jpa.hibernate.ddl-auto=update` so new entities (e.g., `quantity_change_logs`) are created automatically when the backend starts against a freshly initialized `init.sql`.

## 5. Protected Files & Git Hygiene (Verifiable)
- NEVER edit `sample-agent.diff` or `database/init.sql`.
- NEVER commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, or `frontend/dist/`.
- Commit incrementally by feature milestone after verifying each step.

## 6. Verification Checklist per Step
- Backend compiles and passes tests: `.\gradlew.bat test` (from `cateringbox-order/backend/`).
- Backend runs cleanly against fresh `init.sql`: `.\gradlew.bat bootRun` and `GET /api/health` returns `"today":"2026-12-16"`.
- Frontend builds with zero errors: `npm run build` (from `cateringbox-order/frontend/`).
- Browser UI works end-to-end with zero red console errors and persists changes across page reload.
