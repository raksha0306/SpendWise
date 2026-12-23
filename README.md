# SpendWise – Personal Expense and Budget Management System

SpendWise helps people who track purchases in scattered notes see where their money goes. Register locally, enter income and expenses in INR, set monthly limits, then compare the month's net income with your all-time balance.

![SpendWise dashboard with synthetic transactions](docs/dashboard.png)

## Features

- Session login, BCrypt hashes, CSRF tokens and per-account ownership checks.
- Twelve starter categories per account. Add, rename or delete unused categories.
- Transaction create, read, update and delete with search, date and type filters, sorting and 15-row pages.
- Monthly overall and category budgets, usage percentages, remaining amounts and alerts at 80% and above 100%.
- Category chart, six-month income comparison and spending trend. Monthly report with ranked categories, history and spreadsheet-safe transaction CSV.
- JSON endpoints using the same services as the server-rendered forms.

## Windows 10 quick start

1. Install a JDK 17 or 21 if needed. Set JAVA_HOME to the JDK directory and add its bin directory to your user PATH. Check `java -version` and `javac -version` in a new PowerShell terminal.
2. Install MySQL Server 8.0 with the command-line client using MySQL Installer. The default script expects `C:\Program Files\MySQL\MySQL Server 8.0\bin`. An existing server on 3306 can remain running.
3. Open this folder in VS Code. Use Extension Pack for Java. Git is useful for tracking changes. The included Maven Wrapper downloads Maven 3.9.11 and dependencies on first use. A global Maven install is optional.
4. In this folder run the following commands.

```powershell
.\setup.bat
.\test.bat
.\run.bat
```

Open [SpendWise](http://localhost:8080/register), create your account and sign in. Add a Salary income and a Food expense. Set an overall budget for their month and open Reports. Stop the foreground app with Ctrl+C. If 8080 is occupied, set `$env:PORT='8081'` before running and use that port in the browser.

## MySQL and credentials

By default `run.bat` calls setup. It creates a private MySQL data directory under `%LOCALAPPDATA%\SpendWise` once, then starts that instance on 127.0.0.1 port 3317 when needed. It uses the installed server binary without registering a Windows service. It creates `spendwise_db` and grants the local `spendwise` account SELECT, INSERT, UPDATE and DELETE on that database. Hibernate validates the schema at startup.

Generated secrets live outside the repository in `db.properties` and `admin.cnf`. Keep both private and protect your Windows account. Never upload this directory. Do not delete the data directory to fix a startup problem. Inspect its .err log first. If setup is interrupted during first initialization, inspect the files and database before retrying. To stop only the dedicated database after stopping the application, run

```powershell
& "$env:ProgramFiles\MySQL\MySQL Server 8.0\bin\mysqladmin.exe" "--defaults-file=$env:LOCALAPPDATA\SpendWise\admin.cnf" shutdown
```

### Optional existing MySQL server

With an administrator login in MySQL Workbench, inspect existing schemas and accounts first. For a fresh database, execute [schema.sql](database/schema.sql) once. Use a new dedicated local account with these privileges, replacing the placeholder privately.

```sql
CREATE USER 'spendwise'@'localhost' IDENTIFIED BY 'REPLACE_WITH_YOUR_RANDOM_SECRET';
GRANT SELECT, INSERT, UPDATE, DELETE ON spendwise_db.* TO 'spendwise'@'localhost';
```

Set all three variables in your current PowerShell session. See [example values](database/example.properties). An external URL skips local instance setup.

```powershell
$env:SPENDWISE_DB_URL='jdbc:mysql://127.0.0.1:3306/spendwise_db'
$env:SPENDWISE_DB_USER='spendwise'
$env:SPENDWISE_DB_PASSWORD=(Get-Credential -UserName spendwise -Message 'MySQL application account').GetNetworkCredential().Password
.\run.bat
```

## Architecture and project structure

Java 17, Spring Boot 3.5.16, Spring MVC, Spring Security, Bean Validation, Spring Data JPA, Hibernate and MySQL form one executable application. Thymeleaf renders HTML. Bootstrap 5 and Chart.js come from local WebJars.

```text
Browser or Postman → Spring Security → Pages or Api controller
                                     → Accounts, Ledger, Reports
                                     → JPA repositories → Hibernate → JDBC → MySQL

src/main/java/com/spendwise/
  config/        authentication rules and INR display
  controller/    HTML pages and API routes
  dto/           accepted inputs and transaction responses
  entity/        database mappings and income/expense enum
  exception/     safe errors and missing-record signal
  repository/    database access
  service/       ownership, calculations and validation
src/main/resources/
  templates/     pages and shared fragments
  static/        styles and JavaScript
src/test/        isolated tests
database/        MySQL schema and setup
docs/            dashboard screenshot
```

## Editable ER diagram

```mermaid
erDiagram
  USERS ||--o{ CATEGORIES : owns
  USERS ||--o{ TRANSACTIONS : records
  USERS ||--o{ BUDGETS : sets
  CATEGORIES ||--o{ TRANSACTIONS : groups
  CATEGORIES o|--o{ BUDGETS : scopes
  USERS {
    bigint id PK
    varchar full_name
    varchar email UK
    varchar password_hash
    datetime created_at
  }
  CATEGORIES {
    bigint id PK
    bigint user_id FK
    varchar name
    varchar type
  }
  TRANSACTIONS {
    bigint id PK
    bigint user_id FK
    bigint category_id FK
    varchar title
    varchar description
    decimal amount
    varchar type
    date transaction_date
    datetime created_at
  }
  BUDGETS {
    bigint id PK
    bigint user_id FK
    bigint category_id FK
    int budget_month
    int budget_year
    decimal amount
    bigint scope_id
    datetime created_at
  }
```

## Build and test

```powershell
.\mvnw.cmd -version
.\mvnw.cmd compile
.\mvnw.cmd test
.\mvnw.cmd package
java -Ddebug=false -jar target/spendwise-1.0.0.jar
```

Run the JAR after database setup and with the other app process stopped. For PowerShell, quote `"-Ddebug=false"` if needed. Test dependencies include JUnit 5, Mockito, Spring Boot Test and H2. WorkflowTest pins its driver and URL to in-memory H2 with the test profile. Test data is discarded. MySQL-specific constraints also need live checks. See `target/surefire-reports` after testing.

## Authenticated REST API

Use the same session cookie for login and API requests. GET /api/categories lists IDs. GET /api/csrf supplies the header name and token. GET /api/transactions lists a filtered page, POST creates a record. GET, PUT and DELETE /api/transactions/{id} read, replace or remove one record. GET /api/dashboard/summary?month=2026-12 returns totals, budget status, history and recent activity. CSV is available at /reports.csv?month=2026-12.

## Postman walkthrough

Use the same hostname throughout, for example `http://localhost:8080`. Register through the browser first. Postman has its own cookie jar. Keep cookies enabled and disable automatic redirect following while inspecting login.

1. GET `/login`. In the HTML response find the hidden input named `_csrf`. Copy its value. Let Postman retain JSESSIONID.
2. POST `/login` as x-www-form-urlencoded with `username` set to the registered email, `password` and `_csrf`. Successful login redirects to /. A redirect to /login?error means login failed. Retain the refreshed session cookie.
3. GET `/api/csrf`. Example response `{"header":"X-CSRF-TOKEN","token":"<session token>"}`. Use the returned header and token for all subsequent POST, PUT and DELETE requests. Refresh after signing in again. Never save live session values in shared collections.
4. GET `/api/categories`. Use one of your own expense category IDs in the following example. Choose Body → raw → JSON and set Content-Type to application/json.
5. POST `/api/transactions` with this request body.

```json
{"title":"Lunch","description":"Campus cafe","amount":120.50,"type":"EXPENSE","categoryId":3,"transactionDate":"2026-12-08"}
```

Example 201 response assuming category 3 is Food and the new ID is 42.

```json
{"id":42,"title":"Lunch","description":"Campus cafe","amount":120.50,"type":"EXPENSE","categoryId":3,"category":"Food","transactionDate":"2026-12-08"}
```

6. GET `/api/transactions/42` with the returned ID. This is a path variable. GET `/api/transactions?q=cafe&type=EXPENSE&categoryId=3&from=2026-12-01&to=2026-12-31&sort=amount&direction=asc&page=0` uses optional query parameters. Dates are inclusive. The default is date descending. The response contains `items`, `page` and `total`. An empty page can look like `{"items":[],"page":0,"total":0}`.
7. PUT `/api/transactions/42` with the complete request body above and the corrected amount 125. Expect 200 and the updated record.
8. GET `/api/dashboard/summary?month=2026-12`. With just that purchase the response includes `"income":0,"expenses":125.00,"net":-125.00,"balance":-125.00` plus period, spending, budgets, history and recent. Omit month for the current Indian calendar month.
9. DELETE `/api/transactions/42` with the CSRF header. Expect 204 and an empty body. A subsequent GET returns 404. POST `/logout` with the same header to end the session.

## Debug by status

| Code | Meaning here |
|---|---|
| 200 | Read or update succeeded |
| 201 | Created |
| 204 | Deleted |
| 400 | Invalid data, such as an amount of zero |
| 401 | API authentication required |
| 403 | Missing or stale CSRF token on a write, possibly before login is checked |
| 404 | Missing record or one belonging to another account |

GET reads data. POST creates or submits. PUT replaces the editable fields. DELETE removes. The HTML forms use POST for destructive actions because ordinary forms support GET and POST. Never put a password or token into a URL.

## Limitations and future work

The application binds to loopback. It has no password recovery, email verification, bank sync, exchange rates, recurring entries or public deployment configuration. It counts all dated transactions in overall balance, including future entries. The dashboard loads six months of rows into memory and CSV covers the selected month's transactions. For larger datasets, use grouped projections and streaming exports. Consider schema migrations, encrypted backups and a MySQL integration test environment before wider use.
