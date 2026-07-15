# Saurav CRM — Telecom BSS Platform

Full-stack telecom BSS/CRM: **Java Spring Boot** (REST API + JPA + H2 file database)
and **React** (Vite) frontend, styled as a dark ops-console dashboard.

## What's inside

```
saurav-crm/
  backend/    Spring Boot 3, Java 17, Spring Data JPA, H2 file database
  frontend/   React 18 + Vite
```

### Modules (matches your sidebar structure)

- **Subscriber Master** — Subscriber Management (with dynamic postpaid plan dropdown), Search Subscriber
- **Reseller Management** — single unified **Reseller** module (no more Shop/External split), Reseller Sales Report
- **Tariff / Plan Management** — Create Tariff, Tariff Plans, BroadBand Plan
- **SIM Conversion** — Prepaid ↔ Postpaid, SIM swap, and Physical ↔ eSIM conversion, with AI eligibility checks and audit logging
- **Campaign Management** — flexible scheduling, MSISDN management, delivery reporting
- **Invoice** — integration slot for your existing invoice system
- **AI Insights** — Overview, Billing AI, Collections & Risk, Fraud & Retention, Support & Chatbot
  (with a full customer-lookup panel for agents), Reports & Notify

### Latest enhancement round

1. **Reseller Management merged into one module.** The Shop/External distinction is gone — there's a
   single `Reseller` entity and page with the full field set you asked for (business/owner details,
   address, GST/PAN, wallet recharge, discount %, credit limit, payment terms, status, notes), plus
   full Create/Edit/Delete/Search/Pagination/Validation.
2. **SIM Conversion enhanced** — IMSI/KI/OPC/ICCID/MSISDN/SIM Type/Status fields, Physical→eSIM and
   eSIM→Physical conversion types (alongside the existing Prepaid↔Postpaid and SIM swap), a
   Conversion History tab, and a full audit log per request.
3. **Postpaid Plan Selection is now dynamic** — selecting "Postpaid" (or Prepaid/Broadband) in
   Subscriber Management fetches that category's `Active` plans live from the Tariff table. No
   hardcoded values; create a new plan under Tariff / Plan Management and it shows up immediately.
4. **Campaign Management overhauled** — scheduling (immediate, by date/time, multiple days, weekly,
   monthly, before/after/exact time, with repeat), full MSISDN management (manual add, bulk import,
   bulk-select from Subscriber Management, search/filter, remove), and delivery tracking (launch,
   delivery report, retry failed, campaign logs).
5. **Invoice module added** as an integration slot — see `frontend/src/pages/Invoices.jsx` and
   `backend/.../controller/InvoiceController.java` for exactly where to plug in your existing invoice
   system without touching nav/routing elsewhere.

Full table-by-table schema: see `DATABASE_DESIGN.md` in this same folder.

### Latest enhancement round — postpaid → invoice sync, plus the full 13-item CRM spec

- **Postpaid customers now automatically appear in the Invoice module.** This was the
  specific, explicit ask this round: `InvoiceSyncService.ensureCurrentCycleInvoice()`
  runs the moment a Postpaid subscriber is created (`SubscriberController`), whenever a
  subscriber's info is updated, and when a SIM Conversion request completes as
  Prepaid→Postpaid. It creates a current-billing-cycle invoice (looked up against the
  subscriber's plan price in Tariffs) if one doesn't already exist for them - safe to
  call repeatedly, it's a no-op otherwise. A **"Sync Postpaid Subscribers Now"** button
  on the Invoices page backfills anyone who existed before this shipped
  (`POST /api/invoices/sync-postpaid`).
- **Inventory Management** — new module: SIM entity (MSISDN/IMSI/KI/OPC/ICCID/SIM
  Type/Status/Batch/Vendor/Purchase Date), Excel upload with duplicate MSISDN/IMSI/ICCID
  validation, downloadable template, export, assign/unassign to a subscriber.
- **Tariff status workflow** — plans now flow Draft → Active → Inactive/Archived via
  dedicated `/activate`, `/deactivate`, `/archive` endpoints with a confirmation popup
  in the UI; new plans always start as Draft.
- **CBM zero-value removal** — Reseller's Credit Limit, Wallet Balance, Discount %,
  Total/Discount/Payable Amounts are now nullable and show a placeholder (e.g. "Enter
  Opening Balance") instead of `0`/`0.00` until actually set.
- **Reseller Credit Limit section** — added Group Name, Total Amount, and auto-derived
  Discount Amount / Final Payable Amount (matches the spec's example exactly: ₹10,000 at
  15% → ₹1,500 discount, ₹8,500 payable), with a live preview in the create/edit form.
- **Complaint Management** — new module: auto-numbered complaints, the full type/
  priority/status enums from the spec, SLA-hours-by-priority, and a dashboard (open/
  pending/closed/SLA-breached counts + 14-day trend).
- Backend additions follow this project's existing conventions exactly (plain entities,
  `Map<String,Object>` request bodies, controller-level logic, same `GlobalExceptionHandler`
  pattern) rather than introducing a different style in one corner of the app.

### Previous enhancement round

- **CBM (Customer Balance Management)**
  - Prepaid subscribers carry a `balance` field with Recharge/Debit endpoints and a transaction history (`BalanceTransaction`).
  - Reseller wallets: `walletBalance` with Top-up/Debit endpoints and history — visible on the Reseller page.
- **Postpaid rules** — email, alternate number, organization ID, credit limit, and billing cycle day are
  required/validated for postpaid subscribers (`AiService.validatePostpaidRules`), enforced on create/update
  and surfaced as warnings in the UI.
- **Support & Chatbot → Customer Lookup** — agents can search by name/MSISDN/ID while on a call and see the
  full profile, AI 360 (churn/payment risk, sentiment, next-best-offer), postpaid rule warnings, and recent
  invoices in one panel (`GET /api/ai/customer-lookup`).

## Swagger / OpenAPI

`springdoc-openapi-starter-webmvc-ui` was added this round - once you run
`mvn clean install` and start the backend, Swagger UI is available at
`http://localhost:8080/swagger-ui.html`, documenting every controller (existing and new)
automatically from the Spring MVC mappings.

## Running it

### Backend (Spring Boot)

```bash
cd backend
mvn spring-boot:run
```

Runs on **http://localhost:8080**. On first run it seeds the H2 database automatically (`DataLoader`).

- Database file: `backend/data/sauravcrm.mv.db` (created on first run — safe to delete to reset to seed data)
- H2 web console (optional, for poking at the data directly): http://localhost:8080/h2-console
  JDBC URL: `jdbc:h2:file:./data/sauravcrm`, user `sa`, no password

> **A note on this build:** this sandbox's network policy doesn't allow reaching Maven Central, so I could
> not run `mvn compile` here to prove it builds byte-for-byte. I reviewed every file by hand for correctness
> (entities, repository method names, controller wiring, JSON annotations) and it should compile cleanly with
> `mvn clean install` on a machine with normal internet access. If anything doesn't compile, it's most likely
> a small typo — happy to fix it the moment you share the error.

### Switching to MySQL instead of H2

In `backend/pom.xml`, uncomment the `mysql-connector-j` dependency. Then in
`backend/src/main/resources/application.properties`, replace the H2 datasource block with:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/sauravcrm?createDatabaseIfNotExist=true
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.username=root
spring.datasource.password=yourpassword
spring.jpa.database-platform=org.hibernate.dialect.MySQL8Dialect
```

No other code changes needed — the repositories and entities are database-agnostic JPA.

### Frontend (React + Vite)

```bash
cd frontend
npm install
npm run dev
```

Runs on **http://localhost:5173** and proxies `/api/*` to the backend on port 8080 (see `vite.config.js`).

For production, `npm run build` outputs to `frontend/dist` — serve it with any static host, or copy it into
`backend/src/main/resources/static` if you want Spring Boot to serve the built frontend directly from the same
origin (then remove the Vite dev proxy).

## AI layer

Every AI feature (chatbot, bill explanation, report generator, churn/risk scoring, dunning, fraud alerts, etc.)
works out of the box with **rule-based heuristics** — no API keys needed.

To use a real LLM for the chatbot, invoice explanations, and report generation, set these in
`application.properties` (same provider-switch pattern as your `bss-oss-agent` project):

```properties
sauravcrm.llm.provider=groq
sauravcrm.llm.groq.api-key=YOUR_KEY
sauravcrm.llm.groq.model=llama-3.1-8b-instant
```

or

```properties
sauravcrm.llm.provider=ollama
sauravcrm.llm.ollama.base-url=http://localhost:11434
sauravcrm.llm.ollama.model=llama3
```

If the call fails or no provider is set, `LlmService` returns `null` and callers fall back to heuristics —
nothing breaks either way.

## Key endpoints

| Area | Endpoint |
|---|---|
| Subscribers | `GET/POST /api/subscribers`, `GET/PUT /api/subscribers/{id}`, `GET /api/subscribers/{id}/ai-360` |
| CBM (prepaid) | `POST /api/subscribers/{id}/recharge`, `GET /api/subscribers/{id}/balance-history` |
| Postpaid rules | `GET /api/subscribers/{id}/postpaid-rules` |
| Resellers (unified) | `GET/POST /api/resellers` (search + pagination via `?search=&page=&size=`), `GET/PUT/DELETE /api/resellers/{id}`, `GET /api/resellers/sales-report` |
| Reseller wallet | `POST /api/resellers/{id}/topup`, `GET /api/resellers/{id}/balance-history` |
| Tariffs | `GET/POST/PUT/DELETE /api/tariffs` (`?category=Postpaid` etc. powers the dynamic plan dropdown), `GET /api/tariffs/selectable` |
| Tariff status workflow | `POST /api/tariffs/{id}/activate`, `/deactivate`, `/archive` |
| Billing + AI | `/api/billing/invoices`, `/api/billing/invoices/{id}/ai-summary`, `/api/billing/failure-prediction`, `/api/billing/anomalies`, `/api/billing/revenue-leakage`, `/api/billing/revenue-forecast` |
| Invoice module | `GET/POST/PUT/DELETE /api/invoices` (filter by `?status=`, `?subscriberId=`, `?resellerId=`), `POST /api/invoices/sync-postpaid` |
| Inventory Management | `GET/POST/PUT/DELETE /api/inventory`, `GET /api/inventory/search`, `POST /api/inventory/{id}/assign`, `/unassign`, `GET /api/inventory/template`, `/export`, `POST /api/inventory/upload` |
| Complaint Management | `GET/POST/PUT/DELETE /api/complaints`, `GET /api/complaints/search`, `GET /api/complaints/dashboard` |
| SIM Conversion | `GET/POST /api/sim-conversion`, `GET /api/sim-conversion/eligibility`, `PUT /api/sim-conversion/{id}/status`, `GET /api/sim-conversion/{id}/audit-log`, `GET /api/sim-conversion/history` |
| Campaigns | `GET/POST/PUT/DELETE /api/campaigns`, `POST /api/campaigns/{id}/launch`, `POST /api/campaigns/{id}/retry-failed`, `GET /api/campaigns/{id}/delivery-report`, `GET /api/campaigns/{id}/logs` |
| Campaign MSISDN mgmt | `GET/POST /api/campaigns/{id}/targets`, `DELETE /api/campaigns/{id}/targets/{targetId}`, `POST /api/campaigns/{id}/targets/import`, `POST /api/campaigns/{id}/targets/from-subscribers` |
| Cross-cutting AI | `/api/ai/chatbot`, `/api/ai/customer-lookup`, `/api/ai/fraud-alerts`, `/api/ai/risk-scoring`, `/api/ai/dunning-plan`, `/api/ai/churn-summary`, `/api/ai/report`, `/api/ai/insights`, `/api/ai/notifications-plan` |

## Next steps worth considering

- Add Spring Security (JWT) for real authentication/roles (agent vs admin).
- Replace the heuristic AI functions with real ML models or LLM calls where it matters most (churn, fraud).
- Add pagination to the subscriber/invoice list endpoints once the data volume grows.
