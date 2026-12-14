# Point of Sale (POS) System

A desktop Point of Sale application for a small shop, built with **Java Swing**, **JDBC** and **PostgreSQL**, using the **DAO design pattern**.

A sales attendant can register and manage products, search for them, process customer purchases, record payments, and review past sales. Stock is updated automatically and safely when a sale is completed.

## Features

- **Products:** add, edit, search (by name or SKU) and remove products. Removal is a soft delete, so old sales keep their history.
- **New Sale:** build a cart, see the running total, pay by cash, M-Pesa or card, and get a receipt with change.
- **Sales History:** filter sales by date and open any sale to see its items and payment.
- **All-or-nothing sales:** a sale, its items, the stock reduction and the payment are saved in one JDBC transaction. Any failure rolls everything back.
- **Safe stock handling:** the database refuses to sell more than is in stock, even if two sales race for the last item.

## Screenshots

| Products | New Sale |
|---|---|
| ![Products](docs/images/screen_products.png) | ![New Sale](docs/images/screen_new_sale.png) |

## Technology

| Part | Used |
|---|---|
| Language | Java 11 or newer |
| GUI | Swing |
| Database | PostgreSQL |
| Database access | JDBC (`lib/postgresql-42.7.15.jar`) |

## Getting started

### 1. Prerequisites

- JDK 11 or newer
- PostgreSQL
- VS Code with the Java extension pack (or any Java IDE)

### 2. Create the database

```
psql -U postgres -c "CREATE DATABASE pos_db;"
psql -U postgres -d pos_db -f database/schema.sql
```

The schema also inserts one sample attendant and four sample products.

### 3. Configure the connection

Copy `config/db.properties.example` to `config/db.properties` and put in your PostgreSQL password:

```
db.url=jdbc:postgresql://localhost:5432/pos_db
db.user=postgres
db.password=YOUR_PASSWORD_HERE
```

`config/db.properties` is ignored by Git, so your password stays on your machine.

### 4. Run

**VS Code:** open the project folder, wait for "Java: Ready", open `src/com/pos/Main.java` and click **Run**.

**Command line (Windows PowerShell):**

```
javac -cp "lib/*" -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp "bin;lib/*" com.pos.Main
```

**Command line (Linux / macOS):**

```
javac -cp "lib/*" -d bin $(find src -name "*.java")
java -cp "bin:lib/*" com.pos.Main
```

Run from the project root, because the program reads `config/db.properties` using a relative path.

## Architecture

![Architecture](docs/images/architecture.png)

| Package | Responsibility |
|---|---|
| `com.pos.ui` | Swing screens. No SQL. |
| `com.pos.service` | Business rules and the checkout transaction. |
| `com.pos.dao` | DAO interfaces. |
| `com.pos.dao.impl` | JDBC implementations using `PreparedStatement` and `ResultSet`. |
| `com.pos.model` | Plain data classes. |
| `com.pos.exception` | `BusinessException` and `DAOException`. |
| `com.pos.util` | `DBConnection` and small test programs. |

## Database

![ERD](docs/images/erd.png)

Five tables: `attendants`, `products`, `sales`, `sale_items`, `payments`. The full definition is in [`database/schema.sql`](database/schema.sql).

Key decisions: the price is copied into `sale_items` at sale time, products are soft-deleted, money uses `NUMERIC(12,2)`, and each sale has exactly one payment.

## How a sale is saved

![Checkout flow](docs/images/checkout_flow.png)

## Test programs

Run these from VS Code to check each layer (they use the sample data):

| Class | Checks |
|---|---|
| `TestConnection` | JDBC connects to the database |
| `TestProductDAO` | All product CRUD operations and the duplicate-SKU error |
| `TestCheckout` | A valid sale, rollback on failure, and underpayment |

`TestCheckout` really sells stock, so re-run `database/schema.sql` to reset the data.

## Project structure

```
.
├── config/            db.properties.example
├── database/          schema.sql, erd.mermaid
├── docs/              project report and diagrams
├── lib/               PostgreSQL JDBC driver
└── src/com/pos/       ui, service, dao, dao/impl, model, exception, util
```

## Limitations

- No login yet: sales are recorded against the sample attendant.
- One payment per sale; no refunds or voids.
- Database calls run on the interface thread (fine for a local database).

## Documentation

The full project report is in [`docs/POS_Project_Report.docx`](docs/POS_Project_Report.docx).
