# Saurav CRM — Database Design

Database: **H2 (file-based)** by default, swappable to **MySQL** with no schema changes
(see root `README.md`). Managed entirely through Spring Data JPA — the tables below are
generated automatically from the entity classes in `backend/src/main/java/com/sauravcrm/model`.

---

## 1. Entity-Relationship Overview

```
 Subscriber (1) ────────< BalanceTransaction (ownerType='SUBSCRIBER')
 Subscriber (1) ────────< Invoice (customerType='SUBSCRIBER')
 Subscriber (1) ────────< SimConversionRequest
 Subscriber (N) >──────── CampaignTarget (N)            [optional link, source='SUBSCRIBER']
 Subscriber (N) >──────── Tariff (N)                     [logical link via plan name / category]

 Reseller (1) ──────────< BalanceTransaction (ownerType='RESELLER')
 Reseller (1) ──────────< Invoice (customerType='RESELLER')

 Invoice (1) ───────────< InvoiceLineItem

 Campaign (1) ──────────< CampaignTarget
 Campaign (1) ──────────< CampaignLog

 SimConversionRequest (1) ──< SimConversionAuditLog
```

Notes on the relationships:
- `BalanceTransaction` and `Invoice` use a **polymorphic owner pattern** (`ownerType`/`customerType` +
  `ownerId`/`subscriberId`|`resellerId`) rather than two separate tables, so CBM ledger history and
  invoicing work identically for subscribers and resellers.
- `Tariff` ↔ `Subscriber` is a **soft link** by plan name/category (no FK) — this mirrors how the
  dynamic Postpaid Plan dropdown works: the frontend fetches `Tariff` rows filtered by category and
  the chosen name is copied onto `Subscriber.plan` as a string. This keeps subscriber records simple
  and avoids breaking existing data if a tariff is renamed. If you want referential integrity instead,
  add a `tariffId` FK column to `Subscriber` (see "Suggested hardening" below).
- `CampaignTarget.subscriberId` is nullable because targets can also come from **manual entry** or
  **CSV import**, not just Subscriber Management.

---

## 2. Tables

### `sim_inventory` (new)
| Column | Type | Notes |
|---|---|---|
| id | VARCHAR PK | e.g. `INV-0001` |
| msisdn / imsi / iccid | VARCHAR, unique | duplicate-checked on create and Excel import |
| ki / opc | VARCHAR | |
| sim_type | VARCHAR | `Physical SIM` \| `Micro SIM` \| `Nano SIM` \| `eSIM` |
| status | VARCHAR | `Available` \| `Assigned` \| `Reserved` \| `Blocked` |
| batch_number / vendor / purchase_date | | |
| assigned_subscriber_id | VARCHAR | nullable - FK-by-convention to `subscribers.id` |
| created_date / updated_date / created_by / updated_by | | audit columns |

### `complaints` (new)
| Column | Type | Notes |
|---|---|---|
| id | VARCHAR PK | e.g. `CMP-000001`, auto-generated |
| subscriber_id / msisdn | VARCHAR | |
| complaint_type | VARCHAR | Internet, Voice Call, SMS, Recharge, Top-up, Billing, Invoice, SIM, Network, VAS, Roaming, Others |
| priority | VARCHAR | Low, Medium, High, Critical |
| status | VARCHAR | Open, Assigned, In Progress, Pending Customer, Resolved, Closed |
| assigned_engineer / description / resolution | | |
| sla_hours | INT | derived from priority (Critical=4, High=8, Medium=24, Low=72) |
| created_date / updated_date / closed_date / created_by / updated_by | | audit columns |

### `resellers` (extended this round)
Added on top of the existing table: `group_name` (item 4), `total_amount`, `discount_amount`
(derived), `final_payable_amount` (derived). `credit_limit`, `wallet_balance`, and
`discount_pct` are now nullable (no forced `0.0`) so the UI can show a placeholder
instead of a bare zero (item 3).

### `tariffs` (workflow extended this round)
`status` now flows `Draft → Active → Inactive/Archived` (item 2) via dedicated
`/activate`, `/deactivate`, `/archive` endpoints rather than a generic field update -
`Archived` is terminal. New plans always start as `Draft` regardless of what's posted.

### `invoices` (sync behavior added this round)
No schema change, but every Postpaid subscriber now automatically gets a current-cycle
row here the moment they're created or converted from Prepaid (`InvoiceSyncService`) -
see the root `README.md` for details. `POST /api/invoices/sync-postpaid` backfills any
postpaid subscribers that existed before this was added.

### `subscribers`
Core Subscriber Master table. Prepaid CBM and postpaid billing rules live on the same table since a
subscriber is exactly one type at a time (enforced by `type`).

| Column | Type | Notes |
|---|---|---|
| id | VARCHAR PK | e.g. `SUB-1001` |
| name | VARCHAR | |
| msisdn | VARCHAR | |
| plan | VARCHAR | copied from the selected `tariffs.name` at creation time |
| type | VARCHAR | `Prepaid` \| `Postpaid` \| `Broadband` |
| status | VARCHAR | `Active` \| `Suspended` |
| tenure_months | INT | |
| avg_monthly_usage_gb | DOUBLE | |
| overdue_cycles | INT | |
| address | VARCHAR | |
| balance | DOUBLE | **CBM** — prepaid wallet balance, ignored for postpaid |
| email | VARCHAR | **postpaid rule** |
| alternate_number | VARCHAR | **postpaid rule** |
| organization_id | VARCHAR | **postpaid rule**, nullable — corporate/organization linkage |
| credit_limit | DOUBLE | **postpaid rule** |
| billing_cycle_day | INT | **postpaid rule**, 1–28 |

### `balance_transactions`
CBM ledger — one table for both prepaid subscriber recharges/debits and reseller wallet top-ups/debits.

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK (identity) | |
| owner_type | VARCHAR | `SUBSCRIBER` \| `RESELLER` |
| owner_id | VARCHAR | FK-by-convention to `subscribers.id` or `resellers.id` |
| type | VARCHAR | `RECHARGE` \| `DEBIT` \| `TOPUP` \| `OPENING_RECHARGE` |
| amount | DOUBLE | |
| balance_after | DOUBLE | running balance snapshot after this transaction |
| timestamp | VARCHAR (ISO datetime string) | |
| note | VARCHAR | |

### `resellers`
Single unified reseller module (the former Neotel Shop / External split is gone — differentiate by
`city`/`state` or `notes` instead if you still need to segment them for reporting).

| Column | Type | Notes |
|---|---|---|
| id | VARCHAR PK | e.g. `RS-0001` |
| reseller_name | VARCHAR | required |
| shop_business_name | VARCHAR | |
| owner_name | VARCHAR | |
| mobile_number | VARCHAR | required, 10 digits |
| email | VARCHAR | |
| address | VARCHAR | |
| city | VARCHAR | |
| state | VARCHAR | |
| country | VARCHAR | |
| pin_code | VARCHAR | |
| gst_number | VARCHAR | optional, 15 chars |
| pan_number | VARCHAR | optional, 10 chars |
| wallet_balance | DOUBLE | **CBM** — reseller wallet balance |
| discount_pct | DOUBLE | 0–100 |
| credit_limit | DOUBLE | |
| payment_terms | VARCHAR | e.g. `Net 30`, `Prepaid`, `COD` |
| status | VARCHAR | `Active` \| `Inactive` |
| notes | VARCHAR | |
| monthly_sales | DOUBLE | rollup, used by Sales Report |
| activations | INT | rollup, used by Sales Report |
| commission_rate | DOUBLE | % used in Sales Report commission calc |
| created_at / updated_at | VARCHAR | ISO datetime strings |

### `tariffs`
| Column | Type | Notes |
|---|---|---|
| id | VARCHAR PK | e.g. `TP-01` |
| name | VARCHAR | |
| category | VARCHAR | `Prepaid` \| `Postpaid` \| `Broadband` — this is what the dynamic plan dropdown filters on |
| price | DOUBLE | |
| validity_days | INT | |
| data_gb | INT | 9999 = unlimited |
| voice | VARCHAR | |
| sms | INT | |
| status | VARCHAR | `Active` \| `Draft` — only `Active` plans appear in the Subscriber Management dropdown |
| speed_mbps | INT | broadband only, nullable |

### `invoices` / `invoice_line_items`
Integration point for your existing invoice system (see `InvoiceController` for the integration notes).

| Column (`invoices`) | Type | Notes |
|---|---|---|
| id | VARCHAR PK | e.g. `INV-44210` |
| subscriber_id | VARCHAR | nullable |
| reseller_id | VARCHAR | nullable — exactly one of subscriber_id/reseller_id should be set |
| customer_type | VARCHAR | `SUBSCRIBER` \| `RESELLER` |
| external_reference_id | VARCHAR | optional — ID in your existing external invoice system, if it stays separate |
| cycle | VARCHAR | |
| due_date | VARCHAR | |
| amount | DOUBLE | |
| status | VARCHAR | `Paid` \| `Unpaid` |

| Column (`invoice_line_items`) | Type | Notes |
|---|---|---|
| id | BIGINT PK (identity) | |
| invoice_id | VARCHAR FK → invoices.id | |
| label | VARCHAR | |
| amount | DOUBLE | |

### `sim_conversion_requests`
| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK (identity) | |
| subscriber_id | VARCHAR | |
| conversion_type | VARCHAR | `PREPAID_TO_POSTPAID` \| `POSTPAID_TO_PREPAID` \| `SIM_SWAP` \| `PHYSICAL_TO_ESIM` \| `ESIM_TO_PHYSICAL` |
| status | VARCHAR | `Pending` \| `Approved` \| `Rejected` \| `Completed` |
| requested_date / processed_date | VARCHAR | |
| reason | VARCHAR | |
| old_sim_number / new_sim_number | VARCHAR | |
| imsi_number | VARCHAR | required for SIM-type conversions |
| ki | VARCHAR | |
| opc_value | VARCHAR | |
| iccid | VARCHAR | optional |
| msisdn | VARCHAR | |
| sim_type | VARCHAR | `Physical` \| `eSIM` |
| sim_status | VARCHAR | `Active` \| `Inactive` \| `Blocked` \| `Pending Activation` |
| ai_eligibility_note | VARCHAR | generated by `AiService.simConversionEligibility` |

### `sim_conversion_audit_logs`
| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK (identity) | |
| request_id | BIGINT FK → sim_conversion_requests.id | |
| action | VARCHAR | `CREATED` \| `STATUS_CHANGED` \| `ELIGIBILITY_CHECKED` |
| details | VARCHAR | |
| performed_by | VARCHAR | reserved for when auth/roles are added |
| timestamp | VARCHAR | |

### `campaigns`
| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK (identity) | |
| name | VARCHAR | |
| description | VARCHAR | |
| target_segment | VARCHAR | |
| offer_description | VARCHAR | |
| sms_template | VARCHAR | |
| sender_id | VARCHAR | |
| channel | VARCHAR | `SMS` \| `WhatsApp` \| `Email` \| `Push` |
| status | VARCHAR | `Draft` \| `Scheduled` \| `Active` \| `Completed` |
| start_date / end_date | VARCHAR | |
| target_count | INT | denormalized count, refreshed whenever targets change |
| conversion_rate_pct | DOUBLE | |
| schedule_type | VARCHAR | `IMMEDIATE` \| `DATE` \| `TIME` \| `MULTIPLE_DAYS` \| `WEEKLY` \| `MONTHLY` \| `BEFORE_TIME` \| `AFTER_TIME` \| `EXACT_TIME` |
| schedule_date | VARCHAR | for `DATE` / `EXACT_TIME` |
| schedule_time | VARCHAR | for `TIME` / `BEFORE_TIME` / `AFTER_TIME` / `EXACT_TIME` |
| repeat_enabled | BOOLEAN | |
| repeat_days | VARCHAR | comma-separated weekdays, e.g. `MON,WED,FRI`, for `MULTIPLE_DAYS` / `WEEKLY` |
| repeat_day_of_month | INT | for `MONTHLY` |
| progress_pct | DOUBLE | |
| delivered_count / failed_count | INT | |
| created_at | VARCHAR | |

### `campaign_targets`
MSISDN management — every subscriber/manual/imported number targeted by a campaign.

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK (identity) | |
| campaign_id | BIGINT FK → campaigns.id | |
| msisdn | VARCHAR | |
| subscriber_id | VARCHAR | nullable |
| source | VARCHAR | `SUBSCRIBER` \| `MANUAL` \| `IMPORTED` |
| delivery_status | VARCHAR | `PENDING` \| `SENT` \| `DELIVERED` \| `FAILED` |
| delivered_at | VARCHAR | |
| error_message | VARCHAR | |

### `campaign_logs`
| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK (identity) | |
| campaign_id | BIGINT FK → campaigns.id | |
| timestamp | VARCHAR | |
| event | VARCHAR | `CREATED` \| `STATUS_CHANGED` \| `TARGETS_ADDED` \| `TARGETS_IMPORTED` \| `LAUNCHED` \| `RETRY` |
| details | VARCHAR | |

---

## 3. Equivalent SQL DDL (MySQL-flavored, for reference)

Hibernate generates this automatically (`spring.jpa.hibernate.ddl-auto=update`), but here's the
equivalent DDL if you want to hand this to a DBA or run it against MySQL directly:

```sql
CREATE TABLE subscribers (
  id                    VARCHAR(20) PRIMARY KEY,
  name                  VARCHAR(150) NOT NULL,
  msisdn                VARCHAR(15) NOT NULL,
  plan                  VARCHAR(100),
  type                  VARCHAR(20) NOT NULL,
  status                VARCHAR(20) DEFAULT 'Active',
  tenure_months         INT DEFAULT 0,
  avg_monthly_usage_gb  DOUBLE DEFAULT 0,
  overdue_cycles        INT DEFAULT 0,
  address               VARCHAR(255),
  balance               DOUBLE DEFAULT 0,
  email                 VARCHAR(150),
  alternate_number      VARCHAR(15),
  organization_id       VARCHAR(50),
  credit_limit          DOUBLE DEFAULT 0,
  billing_cycle_day     INT DEFAULT 1
);

CREATE TABLE balance_transactions (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  owner_type     VARCHAR(20) NOT NULL,
  owner_id       VARCHAR(20) NOT NULL,
  type           VARCHAR(30) NOT NULL,
  amount         DOUBLE NOT NULL,
  balance_after  DOUBLE NOT NULL,
  timestamp      VARCHAR(40),
  note           VARCHAR(255)
);
CREATE INDEX idx_balance_txn_owner ON balance_transactions(owner_type, owner_id);

CREATE TABLE resellers (
  id                    VARCHAR(20) PRIMARY KEY,
  reseller_name         VARCHAR(150) NOT NULL,
  shop_business_name    VARCHAR(150),
  owner_name            VARCHAR(150),
  mobile_number         VARCHAR(15) NOT NULL,
  email                 VARCHAR(150),
  address               VARCHAR(255),
  city                  VARCHAR(100),
  state                 VARCHAR(100),
  country               VARCHAR(100),
  pin_code              VARCHAR(10),
  gst_number            VARCHAR(15),
  pan_number            VARCHAR(10),
  wallet_balance        DOUBLE DEFAULT 0,
  discount_pct          DOUBLE DEFAULT 0,
  credit_limit          DOUBLE DEFAULT 0,
  payment_terms         VARCHAR(30),
  status                VARCHAR(20) DEFAULT 'Active',
  notes                 VARCHAR(500),
  monthly_sales         DOUBLE DEFAULT 0,
  activations           INT DEFAULT 0,
  commission_rate       DOUBLE DEFAULT 6,
  created_at            VARCHAR(40),
  updated_at            VARCHAR(40)
);

CREATE TABLE tariffs (
  id             VARCHAR(20) PRIMARY KEY,
  name           VARCHAR(150) NOT NULL,
  category       VARCHAR(30) NOT NULL,
  price          DOUBLE NOT NULL,
  validity_days  INT,
  data_gb        INT,
  voice          VARCHAR(30),
  sms            INT,
  status         VARCHAR(20) DEFAULT 'Draft',
  speed_mbps     INT
);

CREATE TABLE invoices (
  id                    VARCHAR(20) PRIMARY KEY,
  subscriber_id         VARCHAR(20),
  reseller_id           VARCHAR(20),
  customer_type         VARCHAR(20) DEFAULT 'SUBSCRIBER',
  external_reference_id VARCHAR(50),
  cycle                 VARCHAR(30),
  due_date              VARCHAR(30),
  amount                DOUBLE NOT NULL,
  status                VARCHAR(20) DEFAULT 'Unpaid',
  FOREIGN KEY (subscriber_id) REFERENCES subscribers(id),
  FOREIGN KEY (reseller_id) REFERENCES resellers(id)
);

CREATE TABLE invoice_line_items (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  invoice_id  VARCHAR(20) NOT NULL,
  label       VARCHAR(255),
  amount      DOUBLE NOT NULL,
  FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE
);

CREATE TABLE sim_conversion_requests (
  id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
  subscriber_id         VARCHAR(20) NOT NULL,
  conversion_type       VARCHAR(30) NOT NULL,
  status                VARCHAR(20) DEFAULT 'Pending',
  requested_date        VARCHAR(20),
  processed_date        VARCHAR(20),
  reason                VARCHAR(255),
  old_sim_number        VARCHAR(30),
  new_sim_number        VARCHAR(30),
  imsi_number           VARCHAR(20),
  ki                    VARCHAR(64),
  opc_value             VARCHAR(64),
  iccid                 VARCHAR(22),
  msisdn                VARCHAR(15),
  sim_type              VARCHAR(20),
  sim_status            VARCHAR(30),
  ai_eligibility_note   VARCHAR(500),
  FOREIGN KEY (subscriber_id) REFERENCES subscribers(id)
);

CREATE TABLE sim_conversion_audit_logs (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id    BIGINT NOT NULL,
  action        VARCHAR(30),
  details       VARCHAR(500),
  performed_by  VARCHAR(100),
  timestamp     VARCHAR(40),
  FOREIGN KEY (request_id) REFERENCES sim_conversion_requests(id)
);

CREATE TABLE campaigns (
  id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
  name                  VARCHAR(150) NOT NULL,
  description           VARCHAR(500),
  target_segment        VARCHAR(150),
  offer_description     VARCHAR(255),
  sms_template          VARCHAR(500),
  sender_id             VARCHAR(20),
  channel               VARCHAR(20),
  status                VARCHAR(20) DEFAULT 'Draft',
  start_date            VARCHAR(20),
  end_date              VARCHAR(20),
  target_count          INT DEFAULT 0,
  conversion_rate_pct   DOUBLE DEFAULT 0,
  schedule_type         VARCHAR(20) DEFAULT 'IMMEDIATE',
  schedule_date         VARCHAR(20),
  schedule_time         VARCHAR(10),
  repeat_enabled        BOOLEAN DEFAULT FALSE,
  repeat_days           VARCHAR(30),
  repeat_day_of_month   INT,
  progress_pct          DOUBLE DEFAULT 0,
  delivered_count       INT DEFAULT 0,
  failed_count          INT DEFAULT 0,
  created_at            VARCHAR(40)
);

CREATE TABLE campaign_targets (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  campaign_id       BIGINT NOT NULL,
  msisdn            VARCHAR(15) NOT NULL,
  subscriber_id     VARCHAR(20),
  source            VARCHAR(20),
  delivery_status   VARCHAR(20) DEFAULT 'PENDING',
  delivered_at      VARCHAR(40),
  error_message     VARCHAR(255),
  FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE CASCADE,
  FOREIGN KEY (subscriber_id) REFERENCES subscribers(id)
);

CREATE TABLE campaign_logs (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  campaign_id   BIGINT NOT NULL,
  timestamp     VARCHAR(40),
  event         VARCHAR(30),
  details       VARCHAR(500),
  FOREIGN KEY (campaign_id) REFERENCES campaigns(id) ON DELETE CASCADE
);
```

---

## 4. Suggested hardening (not yet applied, so nothing breaks today)

These are optional follow-ups if you want stricter referential integrity once you're ready:

1. Add explicit FK constraints for `subscriber_id` / `reseller_id` columns wherever they're currently
   "FK by convention" (JPA doesn't enforce these by default since the fields are plain Strings, not
   `@ManyToOne` relations) — safest to do this once the CRM is stable, migrating with Flyway/Liquibase.
2. Add a `tariff_id` FK column on `subscribers` alongside `plan` (keep `plan` for backward compatibility
   with existing records / your invoice system, add `tariff_id` for new records).
3. Add a `users`/`roles` table plus a `created_by`/`updated_by` column across tables once Spring
   Security is wired in — several audit fields (`performed_by` on SIM conversion, campaign logs) are
   already shaped to receive this.
4. Consider a `unique` constraint on `subscribers.msisdn` and `resellers.mobile_number` once you're
   sure historical data won't collide.
