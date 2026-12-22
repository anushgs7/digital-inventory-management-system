# StockWise

Inventory and billing for a small shop that sells perishable goods. Stock is received
and billed by scanning barcodes with a phone camera, expiry dates are tracked per
batch, and a dashboard shows what the stock is worth.

Java 21+, Spring Boot 4.1, Thymeleaf, PostgreSQL.

## Run it on your computer

Needs a JDK (21 or newer), Maven and Docker.

```bash
docker compose up -d db      # start PostgreSQL
mvn spring-boot:run          # start the app
```

Open http://localhost:8080. On an empty database the app adds sample products,
stock and bills, and these accounts:

| Username | Password    | Role              |
|----------|-------------|-------------------|
| owner    | `owner1234` | Owner             |
| manager  | `demo1234`  | Inventory manager |
| cashier  | `demo1234`  | Cashier           |

These passwords are for local use only. To choose others, set `APP_OWNER_PASSWORD`
and `APP_DEMO_PASSWORD` before the first start. Set `APP_DEMO_DATA=false` to start
with no sample data.

To wipe the local database and start again: `docker compose down -v`.

## Use it from your phone

Browsers only open the camera on HTTPS pages. With the laptop and phone on the same
Wi-Fi:

```bash
scripts/run-on-phone.sh
```

Open the address it prints, accept the certificate warning, log in and tap
**Scan with camera**. If the page does not load, allow port 8443 in the laptop's
firewall. College and public Wi-Fi often block devices from seeing each other; a
phone hotspot avoids that.

## Put it online

`render.yaml` describes the whole deployment for [Render](https://render.com):

1. Push this folder to a GitHub repository.
2. In Render choose **New > Blueprint** and pick the repository.
3. Enter `APP_OWNER_PASSWORD` and `APP_DEMO_PASSWORD` when asked.

Render provides HTTPS, so the camera works with no extra setup. Free services sleep
when idle, so open the site a few minutes before a demonstration.

On any other host, build the `Dockerfile` and set:

| Variable | Meaning |
|---|---|
| `DB_URL` (or `DB_HOST`, `DB_PORT`, `DB_NAME`) | JDBC address, `jdbc:postgresql://...` |
| `DB_USER`, `DB_PASSWORD` | database login |
| `APP_OWNER_PASSWORD` | password of the first `owner` account |
| `APP_DEMO_DATA`, `APP_DEMO_PASSWORD` | optional sample data |
| `APP_SHOP_NAME`, `APP_CURRENCY`, `APP_TIMEZONE` | default StockWise, ₹, Asia/Kolkata |

## How it works

| Role | Can use |
|---|---|
| Owner | everything, including users and money figures |
| Inventory manager | products, receiving stock, adjustments, stock dashboard |
| Cashier | billing and their own bills |

- **Batches.** Each delivery is a batch with its own expiry date and cost. A product's
  quantity is the sum of its batches.
- **Selling order.** A sale takes from the batch that expires first. Expired batches
  cannot be sold; write them off from the dashboard.
- **One door for stock.** Only `StockService` changes quantities, and each change adds
  a row to `stock_movements` with who, when and why.
- **Safe checkout.** A bill is one database transaction with a lock on each product,
  so it either completes fully or not at all, and the last item cannot be sold twice.
- **Server-side prices.** The browser sends only products and quantities.

## Code layout

```
src/main/java/com/stockwise/inventory/
  config/     security rules, settings, first-run data
  common/     exceptions and shared helpers
  user/       accounts and roles
  product/    catalogue and barcode lookup
  stock/      batches, expiry, StockService
  sales/      checkout and receipts
  dashboard/  summary figures
src/main/resources/
  templates/  pages
  static/js/  scanner.js (camera), billing.js (cart)
```

## Tests

```bash
mvn test
```

They use an in-memory database, so Docker is not needed. They cover first-expiry
selling, expired stock, all-or-nothing checkout, two cashiers competing for one item,
and what each role may open.

## Not included yet

Tax and discounts, returns, suppliers, charts, a stock history screen, barcode label
printing, CSV export, password changes and login rate limiting. See `plan.md`.
