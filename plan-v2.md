# Digital Inventory Management System: Project Plan

> Status: **Draft v2 (simplified), planning only, no code yet.**
> Working title: **StockWise** (rename whenever).
> Builder: solo dev (team of 4 on paper). Deadline is relaxed.

---

## 1. What we're building

A web-based inventory + billing system for a shop that sells **perishable goods** (so expiry tracking matters). Staff add products, receive stock by **scanning barcodes with a phone camera**, and cashiers bill by scanning too. The owner gets a dashboard of stock count, stock worth and what's about to expire.

### Goals
- Accurate stock counts, with every change traceable
- Phone-camera barcode scanning for receiving stock and for billing
- Expiry tracking (batches, FEFO selling, expiring-soon alerts)
- Dashboard: total stock, stock value, low stock, expiring stock, sales
- Role-based access: Owner, Inventory Manager, Cashier
- Clean, layered, well-organised code, deployed on a public HTTPS URL

### Non-goals
- Payment gateways (we only record cash/UPI/card as a label)
- Multi-store, native mobile app, accounting/GST filing
- Purchase orders, customer loyalty, forecasting (maybe later)

---

## 2. Tech stack (kept lean)

| Layer | Choice |
|---|---|
| Language / Framework | **Java 21 + Spring Boot 3.x** (Maven) |
| UI | **Thymeleaf** (server-rendered) + Bootstrap 5, small vanilla JS where needed |
| Auth | **Spring Security**, session login, BCrypt passwords |
| Persistence | Spring Data JPA + **PostgreSQL** |
| Migrations | **Flyway** |
| Validation | Jakarta Bean Validation |
| Barcode scan (camera) | **`html5-qrcode`** JS library in the browser |
| Barcode label generation | ZXing (Java) to make printable labels for testing and for products with no barcode |
| Receipts | Print-friendly HTML page (browser Print / Save as PDF) |
| Tests | JUnit 5 + Mockito for services, a few `@SpringBootTest` flows |
| Deploy | Docker + docker-compose, hosted on Render (or similar) |

**Deliberately left out to stay simple:** JWT, separate SPA, MapStruct, caching layer, Testcontainers, PDF libraries, AOP audit framework.

---

## 3. Roles (3, simple)

| Role | Can do |
|---|---|
| **OWNER** | Everything: dashboard with cost/profit, manage users, products & prices, reports, void sales, approve adjustments |
| **INVENTORY_MANAGER** | Products & categories, receive stock (scan), adjustments (with reason), view stock and expiry. **Cannot** bill or see profit. |
| **CASHIER** | Billing/POS (scan), print receipt, view own sales. **Cannot** touch stock, prices or users. |

The Owner also doubles as admin. If your professor wants a separate ADMIN, it's a small addition, so just say so.

| Capability | Owner | Inv. Manager | Cashier |
|---|:-:|:-:|:-:|
| Manage users | ✅ | ❌ | ❌ |
| Full dashboard (value, profit, sales) | ✅ | ❌ | ❌ |
| Stock dashboard (units, low stock, expiry) | ✅ | ✅ | ❌ |
| Create/edit products, see cost price | ✅ | ✅ | ❌ |
| Change selling price | ✅ | ❌ | ❌ |
| Receive stock / adjust stock | ✅ | ✅ | ❌ |
| Bill customers | ✅ | ❌ | ✅ |
| Void a sale | ✅ | ❌ | ❌ |

Enforced on the server with `@PreAuthorize` plus URL rules, and hidden in the UI as a convenience on top.

---

## 4. Features

### MVP (must ship)
1. **Login / logout**, role-based menus, Owner can create/disable users
2. **Categories & products**: name, SKU, barcode, category, unit, cost price, selling price, tax %, reorder level, `tracks_expiry` flag, active flag
3. **Receive stock (scan)**: scan barcode -> enter qty, **expiry date**, cost -> batch created. Unknown barcode -> quick "new product" form pre-filled with that barcode
4. **Stock tracking with batches**: each product has one or more batches (qty + expiry date). Total on hand = sum of batches
5. **Stock adjustments**: damaged / expired-write-off / correction, with a reason
6. **Billing (scan)**: scan items into a cart -> qty/discount -> pay method -> complete. Stock is deducted automatically from the **earliest-expiring batch first (FEFO)**. Expired batches can't be sold
7. **Receipt**: printable bill page
8. **Dashboard**: see section 6

### Nice-to-have (only after MVP is solid)
- Sales history with search, reprint, returns (stock goes back in)
- Supplier list (just name + contact, linked on stock-in)
- CSV export of stock report
- Barcode label printing page
- Email/browser notification for low stock and expiry

---

## 5. Data design

### Entities
```
User
Category ──< Product ──< StockBatch (batch_no, expiry_date, qty_remaining, cost_price)
Product ──< StockMovement   (append-only history)
Sale ──< SaleItem >── Product   (SaleItem also records which batch it came from)
Supplier (optional)
```

### Tables (draft)
- `users(id, username, password_hash, full_name, role, enabled, created_at)`
- `categories(id, name)`
- `products(id, sku, barcode UNIQUE, name, category_id, unit, cost_price, selling_price, tax_rate, reorder_level, tracks_expiry, active, version)`
- `stock_batches(id, product_id, batch_no, expiry_date NULLABLE, qty_remaining, cost_price, received_at, supplier_id NULLABLE)`
- `stock_movements(id, product_id, batch_id, type, qty_delta, reference, note, created_by, created_at)`
- `sales(id, bill_no, cashier_id, subtotal, discount, tax, total, payment_method, status, created_at)`
- `sale_items(id, sale_id, product_id, batch_id, qty, unit_price, tax_rate, line_total)`  ← **price copied at sale time**

Movement types: `RECEIVE`, `SALE`, `SALE_RETURN`, `ADJUST_DAMAGE`, `ADJUST_EXPIRED`, `ADJUST_CORRECTION`.

### Rules that matter
- **Stock only changes through `StockService`**, which writes the batch update *and* a movement row in one transaction. This gives you a full audit trail and a "who/when/why" for every change.
- **Money is `BigDecimal` / `NUMERIC(12,2)`**, never `double`.
- **No negative stock**: DB `CHECK (qty_remaining >= 0)` plus a service check.
- **Two cashiers, last item:** optimistic locking (`@Version`) so one sale succeeds and the other gets a clean "insufficient stock" error.
- **FEFO:** a sale takes from the batch with the soonest non-expired date first, and can span batches if needed. Non-perishables (`tracks_expiry = false`) just use FIFO by received date.
- **Expired batches** are excluded from sellable stock and show up on the dashboard for write-off.
- **Soft-delete** products (`active=false`), never hard-delete anything referenced by history.
- **Stock value** = Σ(`qty_remaining × batch cost_price`). Retail value = Σ(`qty_remaining × selling_price`).

---

## 6. Dashboard

**Owner:**
- Cards: total products · total units in stock · **stock value (cost)** · retail value · low-stock count · **expiring in 7/30 days** · **expired stock value** · today's sales
- Charts (Chart.js): sales last 7 days · top 5 products · stock value by category
- Tables: low-stock items · expiring soon (with days left) · recent sales

**Inventory Manager:** same but without value, profit and sales figures.
**Cashier:** just their own sales today.

Plain aggregate queries, no caching layer to start. Add one only if it's slow.

---

## 7. Camera barcode scanning (phone)

**How it works:** the page has a "Scan" button -> browser asks for camera permission -> `html5-qrcode` reads the barcode from the video feed -> the code is sent to `GET /api/products/by-barcode/{code}` -> the page reacts.

**Receive stock flow:** scan -> product found? ask qty + expiry date (+ cost) -> save. Not found? "Create product" form with the barcode filled in.

**Billing flow:** scan -> add to cart -> scanning again increases qty -> adjust/remove -> pay -> done.

**Practical notes:**
- Works on Android Chrome and iPhone Safari. Rear camera selected by default.
- **Needs HTTPS.** Dev plan: run the app on the laptop and expose it to the phone with a free **Cloudflare Tunnel or ngrok** HTTPS URL. Prod: the host provides HTTPS.
- Add a ~1.5s cooldown after each successful scan so one barcode doesn't register 5 times.
- Always include a **"type the code" fallback** box, for damaged barcodes and as demo insurance.
- Supported formats: EAN-13, UPC-A, Code 128 (QR optional).
- Scanning is just the input method. All business rules live in the backend, so the scanner stays a ~50-line JS file.
- For testing/demo, we'll include a page that generates and prints barcode labels.

---

## 8. Project structure

Layered monolith, **package-by-feature**.

```
inventory-system/
├── pom.xml
├── Dockerfile
├── docker-compose.yml           # app + postgres for local dev
├── README.md
├── docs/                        # plan.md, ERD, SRS, UML, deployment notes
└── src/
    ├── main/
    │   ├── java/com/<team>/inventory/
    │   │   ├── InventoryApplication.java
    │   │   ├── config/          # SecurityConfig
    │   │   ├── common/          # exceptions, global error handler, utils
    │   │   ├── user/            # User, Role, auth, user management
    │   │   ├── catalog/         # Category, Product (controller/service/repo/dto)
    │   │   ├── stock/           # StockBatch, StockMovement, StockService (only place stock changes)
    │   │   ├── sales/           # Sale, SaleItem, BillingService, receipt
    │   │   ├── barcode/         # barcode lookup + label generation
    │   │   └── dashboard/       # DashboardService (aggregate queries)
    │   └── resources/
    │       ├── application.yml / application-prod.yml
    │       ├── db/migration/    # V1__init.sql, V2__...
    │       ├── templates/       # Thymeleaf pages
    │       └── static/          # css, js (scanner.js), chart.js
    └── test/java/...
```

**Layering rules:** Controller -> Service -> Repository. Controllers never touch repositories. Forms and views use DTOs, not entities. Checkout is one `@Transactional` method. Secrets come from environment variables, never from git.

---

## 9. Main pages

| Page | Who |
|---|---|
| Login | all |
| Dashboard | role-based content |
| Products list / add / edit | Owner, Manager |
| **Receive stock (scan)** | Owner, Manager |
| Stock & batches (with expiry colours: green / amber / red) | Owner, Manager |
| Stock adjustments | Owner, Manager |
| **Billing (scan)** | Owner, Cashier |
| Sales history + receipt | Owner, Cashier (own) |
| Users | Owner |
| Barcode labels | Owner, Manager |

---

## 10. Security (the essentials)

- BCrypt hashing; first-login password change for seeded Owner account
- Role checks on the server (`@PreAuthorize` + URL rules), CSRF on
- Validation on every form; JPA parameterised queries
- Cost/profit data only included in views for roles allowed to see it
- HTTPS in prod, secure cookies, secrets in env vars

---

## 11. Deployment

- **Local:** `docker-compose up` (app + Postgres)
- **Prod:** **Render** (Docker deploy from GitHub) + **Neon** or Render Postgres. It gives HTTPS automatically, which the camera needs. Free tiers sleep when idle, so warm it up before any demo. A backup option is an always-free VPS with Docker + Caddy.
- Flyway runs migrations on startup; `/actuator/health` for health checks
- Seed script: ~40 products, several batches with mixed expiry dates (some expired, some expiring soon) and a few days of sales, so the dashboard looks alive in the demo
- Basic GitHub Actions: build + run tests on push

---

## 12. Testing (focused)

Unit and flow tests on the parts that can go wrong:
- Sale reduces stock exactly once, and a failed sale saves nothing
- FEFO picks the earliest non-expired batch and spans batches correctly
- Expired batches can't be sold
- Insufficient stock is rejected
- Cashier gets 403 on inventory pages
- Sum of batch quantities equals product total

Plus a manual demo script: receive stock with expiry -> bill it -> dashboard updates.

---

## 13. Roadmap (solo, relaxed)

| Phase | Scope | Est. |
|---|---|---|
| 0 | Setup: Spring Boot, Docker + Postgres, Flyway, Git, first deploy ("hello" on HTTPS) | 2–3 days |
| 1 | Login, roles, user management | 4 days |
| 2 | Categories + products CRUD | 4 days |
| 3 | Stock core: batches, movements, StockService, receive (manual), adjust | 5 days |
| 4 | **Camera scanning**: scanner.js, barcode lookup, scan-to-receive, quick-add | 4 days |
| 5 | **Billing**: cart, FEFO deduction, payment, receipt, scan-to-bill | 6 days |
| 6 | Dashboard (KPIs, expiry, charts) | 4 days |
| 7 | Polish, tests, seed data, deploy, label generator | 5 days |
| 8 | Docs: SRS, UML, ERD, report | 1–2 weeks |

**Phases 0–6 are the MVP.** Phase 0 deliberately includes a first deploy, so HTTPS + phone camera get proven on day one instead of discovered broken at the end.

Build order tip: prove the phone camera scan in a tiny throwaway page first (before Phase 4), since it's the riskiest and most fun part.

---

## 14. Risks

| Risk | Plan |
|---|---|
| Camera scan fussy in some conditions | Good-light tips, cooldown, manual entry fallback, test on real products early |
| Phone can't reach dev server over HTTPS | Cloudflare Tunnel / ngrok, or just test on the deployed URL |
| Stock bugs (double-sell, wrong expiry batch) | Single `StockService`, `@Version`, the tests listed above |
| Solo workload | Strict MVP line at Phase 6; everything in "nice-to-have" is optional |
| Free host sleeps during demo | Warm up first; keep local Docker copy as backup |

---

## 15. Documentation to produce later

- **SRS** (requirements, use cases, non-functional requirements): most of it can be pulled straight from this plan
- **UML**: use-case diagram, class diagram, ER diagram, sequence diagrams (scan-to-receive, checkout), activity diagram (FEFO deduction)
- Short user manual with screenshots, plus the deployment notes

---

## 16. Definition of done (MVP)

- [ ] 3 roles working with server-side enforcement
- [ ] Products CRUD; stock changes only via StockService
- [ ] **Phone camera** scans to receive stock (with expiry date)
- [ ] **Phone camera** scans to bill; FEFO deduction; printable receipt
- [ ] Dashboard: total units, **stock value**, low stock, **expiring/expired**, today's sales
- [ ] Live on a public HTTPS URL with seeded demo data
- [ ] README + core tests passing
