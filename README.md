# Java Banking Management System

**A console-based banking simulator demonstrating Java, JDBC, relational database design and transaction handling.**

> Educational project — use only fictional users and test data. It is not designed for real banking.

## Overview

The project models basic banking operations using a Java command-line interface backed by MySQL. It is a practical exploration of connecting Java applications to relational databases and grouping balance updates into database transactions.

| Capability | Implementation |
| --- | --- |
| User management | Register and sign in with an email and password |
| Account management | Create an account, generate an account number |
| Transactions | Deposit, withdraw and transfer between accounts |
| Balance inquiry | View the balance after PIN verification |
| Data persistence | MySQL tables accessed through JDBC prepared statements |

## Architecture

```mermaid
flowchart TD
    A[BankingApp - CLI] --> B[User]
    A --> C[Accounts]
    A --> D[AccountManager]
    B --> E[JDBC Connection]
    C --> E
    D --> E
    E --> F[(MySQL)]
```

- [Original system architecture](System_architecture/System_architecture.png)
- [Original database diagram](Databases/database_schema.img.png)
- [Database setup script](Databases/schema.sql)

## Technology stack

Java (project configured for JDK 26) · JDBC · MySQL · Maven

## Run locally

1. Install JDK 26, Maven and MySQL.
2. Import `Databases/schema.sql` into a **local development** MySQL instance using MySQL Workbench or the MySQL CLI.
3. Set your own database connection values. Example for PowerShell:

```powershell
$env:BANK_DB_URL = "jdbc:mysql://localhost:3306/banking_system"
$env:BANK_DB_USER = "root"
$env:BANK_DB_PASSWORD = "your-local-database-password"
mvn compile
mvn exec:java '-Dexec.mainClass=BankingApp'
```

Use a restricted database user rather than root for anything beyond local practice. Never commit credentials.

## Suggested manual verification

- Register two fictional users and open an account for each.
- Deposit a positive amount and confirm the new balance.
- Attempt to deposit or withdraw zero/negative values; the request should be rejected.
- Attempt to withdraw more than the available balance.
- Transfer funds to the second account and confirm both balances.
- Try a transfer with an unknown recipient; check that the debit is rolled back.
- Try a wrong PIN and confirm that the operation is denied.

These are verification scenarios, not a claim that all integration tests have been run.

## Limitations and next steps

The current simulator uses plaintext application passwords/PINs and floating-point amounts in Java. It does not provide production authentication, concurrent transaction guarantees or a full transaction audit ledger. Next steps are password/PIN hashing, BigDecimal money handling, stronger row locking, better exception handling, automated integration tests and a Spring Boot REST API.

## Author

Prem Sagar Thakur · [GitHub](https://github.com/Premsagar987)
