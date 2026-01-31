# Wallet Service

![Java](https://img.shields.io/badge/Java-17-blue) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-blue) ![Docker](https://img.shields.io/badge/Docker-blue)

## 1. Overview

This project is a **Wallet Service**, a Java-based microservice designed to manage user funds. It provides a RESTful API for creating wallets, depositing, withdrawing, and transferring money between them. The service is built with a strong focus on professionalism, robustness, and data consistency, as one would expect in a real-world production environment.

The implementation adheres to modern software engineering best practices, including a clean, layered architecture, comprehensive testing, and full containerization for easy deployment and scalability.

## 2. Core Features

- **Wallet Management**: Create and manage wallets for users.
- **Fund Operations**: Deposit to, withdraw from, and transfer funds between wallets.
- **Balance Inquiry**: Retrieve the current balance of any wallet.
- **Historical Balance**: Retrieve a wallet's balance at any specific point in the past.
- **Full Audit Trail**: Every monetary operation is recorded as an immutable transaction, ensuring full traceability.

## 3. Architectural Design & Decisions

The service is built using a classic **Layered Architecture** on top of the Spring Boot framework. This design promotes a clear separation of concerns, making the application easier to develop, test, and maintain.

```mermaid
graph TD
    subgraph Wallet Service
        A[API Layer - Controllers] --> B[Service Layer - Business Logic]
        B --> C[Data Access Layer - Repositories]
        C --> D[(Database - PostgreSQL)]
    end

    Client --> A
```

### Key Design Choices

#### 3.1. Balance Calculation: Event Sourcing Approach

To meet the requirements for a **full audit trail** and **historical balance queries**, the wallet's balance is not stored as a mutable field in the `wallets` table. Instead, we adopt a design inspired by Event Sourcing:

- **Immutable Transactions**: Every operation (deposit, withdrawal, transfer) is recorded as an immutable `Transaction` record. These records are the single source of truth.
- **Dynamic Balance Calculation**: 
    - The **current balance** is calculated in real-time by summing the `amount` of all transactions associated with a wallet (`SUM(amount)`).
    - The **historical balance** at a given timestamp `T` is calculated by summing the `amount` of all transactions that occurred on or before that timestamp (`SUM(amount) WHERE timestamp <= T`).

This approach provides perfect auditability and avoids data consistency issues that can arise from denormalized, mutable balance fields.

#### 3.2. Concurrency Control: Pessimistic Locking

Financial applications are highly susceptible to race conditions (e.g., two concurrent withdrawals leading to a negative balance). To guarantee data integrity, we employ **pessimistic locking** at the database level.

- **How it works**: Before any operation that modifies a wallet's state (deposit, withdrawal, transfer), the service acquires an exclusive lock on the corresponding wallet row in the database (using `SELECT ... FOR UPDATE`).
- **Benefit**: This lock forces any other concurrent transaction attempting to modify the same wallet to wait until the current transaction is complete. This serializes access to a single wallet, effectively preventing race conditions and ensuring that balance checks and updates are atomic.

#### 3.3. Deadlock Prevention in Transfers

A fund transfer involves locking two wallet records (source and destination). If two concurrent transfers happen between the same two wallets but in opposite directions, a deadlock can occur. 

- **Solution**: We prevent deadlocks by always acquiring locks in a **consistent order**. In this implementation, we lock the wallets based on their UUIDs, always locking the wallet with the lexicographically smaller UUID first, regardless of whether it's the source or destination.

#### 3.4. Idempotency

To prevent duplicate operations in case of client retries or network issues, API endpoints for creating transactions (deposit, withdrawal, transfer) support an optional `referenceId`. The system guarantees that a transaction with a given `referenceId` can only be processed once. Subsequent attempts with the same `referenceId` will be rejected with a `409 Conflict` status.

## 4. Technology Stack

| Component | Technology | Justification |
| :--- | :--- | :--- |
| **Framework** | Spring Boot 3.2.3 | Provides a robust, convention-over-configuration framework for building production-ready microservices quickly. |
| **Language** | Java 17 | A stable Long-Term Support (LTS) version of Java with modern language features. |
| **Data Access** | Spring Data JPA / Hibernate | Simplifies data access logic with a powerful repository pattern and ORM capabilities. |
| **Database** | PostgreSQL 15 | A reliable, open-source relational database with strong ACID compliance, perfect for financial data. |
| **Testing** | JUnit 5, Mockito, Testcontainers | A comprehensive testing suite for unit, integration, and concurrency tests. |
| **Build Tool** | Maven | The de-facto standard for dependency management and building in the Java ecosystem. |
| **Containerization** | Docker & Docker Compose | For creating reproducible environments and simplifying deployment. |

## 5. How to Run the Service

You can run the service using either Docker Compose (recommended) or by running the Java application directly with a manually configured database.

### 5.1. Running with Docker Compose (Recommended)

This is the easiest way to get the entire environment up and running, including the PostgreSQL database.

**Prerequisites**:
- Docker
- Docker Compose

**Steps**:

1.  **Clone the repository**:
    ```sh
    git clone <repository-url>
    cd wallet-service
    ```

2.  **Build and run the services**:
    ```sh
    docker-compose up --build
    ```
    This command will:
    - Build the Java application using a multi-stage Dockerfile.
    - Start a PostgreSQL container.
    - Start the Wallet Service container, connecting it to the database.

3.  **The service is now running!**
    - The API is available at `http://localhost:8080`.
    - The health check endpoint is at `http://localhost:8080/api/v1/health`.

4.  **(Optional) Access the database with pgAdmin**:
    If you want to inspect the database, you can start the pgAdmin service:
    ```sh
    docker-compose --profile tools up
    ```
    - pgAdmin is available at `http://localhost:5050`.
    - Login with `admin@recargapay.com` / `admin`.
    - Add a new server with the following details:
        - **Host**: `postgres`
        - **Port**: `5432`
        - **Username**: `postgres`
        - **Password**: `postgres`

### 5.2. Running Locally with Maven

**Prerequisites**:
- Java 17
- Maven
- A running PostgreSQL instance

**Steps**:

1.  **Configure the database**:
    - Create a PostgreSQL database named `walletdb`.
    - Update the database connection details in `src/main/resources/application.properties` if they differ from the defaults (user/pass: `postgres`).

2.  **Build the project**:
    ```sh
    mvn clean install
    ```

3.  **Run the application**:
    ```sh
    mvn spring-boot:run
    ```

4.  **The service is now running** at `http://localhost:8080`.

## 6. How to Run Tests

The project has a comprehensive test suite covering unit, integration, and concurrency scenarios.

To run all tests, execute the following Maven command from the root directory:

```sh
mvn test
```

This will run:
- **Unit Tests** (`*Test.java`): Located in `src/test/java`, these tests use Mockito to verify the business logic in isolation.
- **Integration Tests** (`*IntegrationTest.java`): Also in `src/test/java`, these tests use `@SpringBootTest` and an in-memory H2 database to test the full application stack, from the API controller down to the database.

## 7. API Documentation

The API is rooted at `/api/v1`.

--- 

### `POST /wallets`

Creates a new wallet for a user.

**Request Body**:
```json
{
  "userId": "user-12345"
}
```

**Success Response (201 Created)**:
```json
{
  "id": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
  "userId": "user-12345",
  "balance": 0,
  "createdAt": "2026-01-30T12:00:00Z",
  "updatedAt": "2026-01-30T12:00:00Z"
}
```

--- 

### `POST /wallets/{walletId}/deposits`

Deposits funds into a wallet.

**Request Body**:
```json
{
  "amount": 100.50,
  "referenceId": "deposit-ref-001" // Optional for idempotency
}
```

**Success Response (200 OK)**:
```json
{
  "id": "tx-id-1",
  "walletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
  "type": "DEPOSIT",
  "amount": 100.50,
  "balanceAfter": 100.50,
  "referenceId": "deposit-ref-001",
  "timestamp": "2026-01-30T12:05:00Z"
}
```

--- 

### `POST /wallets/{walletId}/withdrawals`

Withdraws funds from a wallet.

**Request Body**:
```json
{
  "amount": 30.00,
  "referenceId": "withdraw-ref-002" // Optional
}
```

**Success Response (200 OK)**:
```json
{
  "id": "tx-id-2",
  "walletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
  "type": "WITHDRAWAL",
  "amount": -30.00,
  "balanceAfter": 70.50,
  "referenceId": "withdraw-ref-002",
  "timestamp": "2026-01-30T12:10:00Z"
}
```

--- 

### `POST /transfers`

Transfers funds between two wallets.

**Request Body**:
```json
{
  "fromWalletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
  "toWalletId": "f9e8d7c6-b5a4-3210-fedc-ba9876543210",
  "amount": 20.00,
  "referenceId": "transfer-ref-003" // Optional
}
```

**Success Response (200 OK)**:
```json
{
    "transferId": "tx-out-id-3",
    "fromWalletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
    "toWalletId": "f9e8d7c6-b5a4-3210-fedc-ba9876543210",
    "amount": 20.00,
    "fromWalletBalanceAfter": 50.50,
    "toWalletBalanceAfter": 20.00,
    "referenceId": "transfer-ref-003",
    "timestamp": "2026-01-30T12:15:00Z"
}
```

--- 

### `GET /wallets/{walletId}/balance`

Retrieves the balance of a wallet. Can be used for current or historical balance.

**Query Parameters**:
- `at` (optional, ISO-8601 format `YYYY-MM-DDTHH:mm:ssZ`): If provided, returns the balance at that specific timestamp.

**Success Response (200 OK) - Current Balance**:
```json
{
  "walletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
  "balance": 50.50,
  "asOf": "2026-01-30T12:20:00Z",
  "isHistorical": false
}
```

**Success Response (200 OK) - Historical Balance**:
```json
{
  "walletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
  "balance": 100.50,
  "asOf": "2026-01-30T12:08:00Z",
  "isHistorical": true
}
```

--- 

### `GET /wallets/{walletId}/transactions`

Retrieves the full transaction history for a wallet, ordered from newest to oldest.

**Success Response (200 OK)**:
```json
[
    {
        "id": "tx-id-3",
        "walletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
        "type": "TRANSFER_OUT",
        "amount": -20.00,
        "balanceAfter": 50.50,
        "referenceId": "transfer-ref-003-OUT",
        "relatedTransactionId": "tx-in-id-3",
        "timestamp": "2026-01-30T12:15:00Z"
    },
    {
        "id": "tx-id-2",
        "walletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
        "type": "WITHDRAWAL",
        "amount": -30.00,
        "balanceAfter": 70.50,
        "referenceId": "withdraw-ref-002",
        "timestamp": "2026-01-30T12:10:00Z"
    },
    {
        "id": "tx-id-1",
        "walletId": "a1b2c3d4-e5f6-7890-1234-567890abcdef",
        "type": "DEPOSIT",
        "amount": 100.50,
        "balanceAfter": 100.50,
        "referenceId": "deposit-ref-001",
        "timestamp": "2026-01-30T12:05:00Z"
    }
]
```

## 8. Trade-offs and Compromises

Given the time constraint of 6-8 hours, certain choices were made:

- **No Asynchronous Processing**: All operations are synchronous. In a high-throughput production system, operations like fund transfers might be handled asynchronously using a message queue (e.g., RabbitMQ, Kafka) to improve responsiveness and resilience. This would add significant complexity not suitable for the project's scope.
- **Simplified User Model**: The service only deals with a `userId` string. A real-world application would have a more complex user entity and potentially integrate with a dedicated authentication/authorization service (e.g., using OAuth2/OIDC).
- **Performance of Balance Calculation**: Calculating the balance by summing all transactions can become slow for wallets with a very large history. A production-grade optimization would be to use **snapshots**: periodically store the calculated balance and only sum transactions that occurred after the last snapshot. This was omitted for simplicity, as the current approach is perfectly valid and robust for a moderate number of transactions.
- **Basic Error Reporting**: The error responses are structured JSON but could be enhanced to follow a more detailed standard like RFC 7807 (Problem Details for HTTP APIs).

These trade-offs were made consciously to deliver a complete, robust, and well-tested solution within the specified timeframe, without compromising on the core requirements of correctness and data integrity.
