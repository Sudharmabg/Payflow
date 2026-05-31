# PayFlow - Digital Payments Backend

PayFlow is a simplified, production-grade digital payments backend inspired by UPI applications such as Google Pay and PhonePe. It is built on a clean, layered architecture using Java 21, Spring Boot 3.3.4, Spring Data JPA, and H2 Database.

---

## 1. Project Overview

PayFlow exposes REST APIs that enable:
- User registration with validation and uniqueness constraints.
- User lookup by ID and UPI ID.
- Seamless, transactional wallet transfers between users with concurrency protections.
- Aggregated user transaction statements.
- Financial analytics (e.g., top users by balance, transaction volume).

---

## 2. Architecture

PayFlow utilizes a standard **layered architecture** to separate concerns:

```text
[ REST API / Client ]
        │
        ▼
┌──────────────────┐
│    Controller    │  <-- UserController, TransactionController, AnalyticsController
└──────────────────┘
        │
        ▼
┌──────────────────┐
│     Service      │  <-- UserService, TransactionService
└──────────────────┘
        │
        ▼
┌──────────────────┐
│    Repository    │  <-- UserRepository, TransactionRepository
└──────────────────┘
        │
        ▼
┌──────────────────┐
│  H2 Database /   │  <-- In-memory Relational Database Engine
│  Persistence     │
└──────────────────┘
```

- **Controller Layer**: Intercepts HTTP requests, performs basic DTO schema validation via JSR-380 `@Valid`, maps input DTOs, and returns standard HTTP ResponseEntities.
- **Service Layer**: Implements domain business logic. Manages transactions using Spring's `@Transactional` (using locking mechanisms to guarantee ACID properties).
- **Repository Layer**: Extends `JpaRepository`. Interacts with H2 via Hibernate to run derived queries, JPQL, or native queries.
- **Entity/Database Layer**: Defines the core schema models (User, Transaction) persisted in the relational database.

---

## 3. Request Lifecycle

The request lifecycle in PayFlow follows the standard Spring MVC routing system:

```text
HTTP Request ──> DispatcherServlet ──> HandlerMapping ──> HandlerAdapter ──> Controller ──> Service ──> Repository ──> H2 DB
                                                                                                                      │
HTTP Response <── DispatcherServlet <──────────────────────────────────────── Controller <── Service <── Repository <─┘
```

1. **Client Request**: The client sends an HTTP request (e.g., `POST /transactions`).
2. **DispatcherServlet**: Front controller that intercepts all incoming requests.
3. **HandlerMapping**: Finds the appropriate Controller handler mapping based on request URL and HTTP method.
4. **HandlerAdapter**: Invokes the controller method matching the mapped handler.
5. **Serialization/Validation**: Jackson ObjectMapper parses the JSON payload into a request DTO, and Hibernate Validator verifies constraints.
6. **Controller**: Receives the validated DTO and forwards it to the Service layer.
7. **Service**: Starts a database transaction. Locks sender/receiver records, verifies logic, performs updates, and writes transactions.
8. **Repository**: Sends SQL commands to H2.
9. **Response Processing**: The database commits. Service returns a DTO. Controller wraps it in a ResponseEntity. Jackson ObjectMapper serializes it back to JSON and sends the HTTP response back to the client.

---

## 4. Serialization & CamelCase vs Snake_case

Serialization converts Java objects to JSON, while deserialization converts JSON to Java objects.

### `@RequestBody` & Jackson ObjectMapper
- `@RequestBody` annotation binds the HTTP request body directly to a Java DTO. Under the hood, Spring Boot uses **Jackson's ObjectMapper** to parse the raw JSON stream into a typed Java class.
- By default, Jackson maps JSON properties to Java fields with the exact same name.

### `upiId` vs `upi_id`
- Java variables standardly use camelCase (`upiId`), whereas databases and some API standards use snake_case (`upi_id`).
- If a client posts:
  ```json
  { "upi_id": "rahul@upi" }
  ```
  But the Java DTO has `private String upiId;`, Jackson will not automatically map it (leaving `upiId` as `null`), unless custom configurations or annotations are used.
- Jackson uses camelCase by default. If snake_case is desired, you can use:
  - `@JsonProperty("upi_id")` on the specific field.
  - `@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)` on the DTO class.
- PayFlow uses standard camelCase serialization (e.g., `upiId`) to match corporate enterprise standards.

---

## 5. Spring Boot Features

Spring Boot significantly simplifies Spring application development through three primary features:

### 1. Embedded Server (Tomcat)
Instead of packaging the application as a `.war` file and deploying it onto an external web server, Spring Boot embeds Apache Tomcat within the runtime JAR file. You can start the server instantly using `java -jar`.

### 2. Auto-Configuration
Spring Boot scans classpaths and automatically configures beans based on discovered jar dependencies. For example:
- Since `spring-boot-starter-data-jpa` and `h2` are on the classpath, Spring Boot automatically instantiates a DataSource, EntityManagerFactory, and TransactionManager without requiring manual XML configuration.

### 3. Production-Ready Defaults
Configures highly optimized connection pools (HikariCP), logging mechanisms (Logback), and integrates Spring Boot Actuator for health checks and metrics monitoring without manual boilerplate.

---

## 6. Spring Framework vs Spring Boot

| Feature | Spring Framework | Spring Boot |
| :--- | :--- | :--- |
| **Core Goal** | Provide Dependency Injection (DI) and core enterprise libraries. | Simplify and speed up building Spring applications. |
| **Configuration** | Heavy manual configuration via XML or `@Configuration` Java classes. | Auto-configuration based on classpath starters and sensible defaults. |
| **Server Setup** | Requires setting up an external application server (Tomcat, Wildfly). | Embedded server out-of-the-box (`java -jar`). |
| **Dependency Management**| Developers must manually align and resolve versions for all transitives. | Grouped standard starter packages (`spring-boot-starter-web`) manage compatible versions. |

---

## 7. Stateless REST Architecture

REST (Representational State Transfer) is a stateless architectural style.
- **Statelessness** means that every HTTP request from a client must contain all the information necessary to understand and complete the request. The server must not store any session state about the client on its heap.
- **Benefits**:
  - **Scalability**: Any instance of a cluster can serve any request since no session state is local to a specific node.
  - **Fault Tolerance**: If an instance crashes, another instance can handle subsequent requests seamlessly.
  - **Simplicity**: Simplifies cache structures and clustering setups.

---

## 8. Persistence vs Memory Collections

Why do we store data in a database rather than a simple Java List?
1. **Durability**: Memory collections are volatile. If the JVM restarts, crashes, or shuts down, all data is lost. Databases persist data to disk.
2. **Memory Limitations**: A Java List resides in JVM Heap memory. As data grows, heap memory exhausts, causing `OutOfMemoryError`. Databases use disk space, allowing gigabytes to terabytes of storage.
3. **Concurrency and ACID**: Databases offer Isolation levels (e.g., locking) to handle multiple threads safely. Java lists are not safe from race-conditions unless manually synchronized (which drastically decreases performance).
4. **Efficient Queries**: Databases index records, allowing logarithmic `O(log N)` search times. Java lists require sequential `O(N)` scans.

---

## 9. Query Approaches in JPA

| Approach | Advantages | Disadvantages |
| :--- | :--- | :--- |
| **Derived Query Methods** | - Fully type-safe.<br>- Checked at compile time.<br>- Zero query writing required. | - Not suitable for complex multi-table joins or highly customized aggregates. |
| **JPQL (Java Persistence Query Language)** | - Database agnostic (abstracts SQL).<br>- Validated during application bootstrap.<br>- Supports typed results. | - Can become verbose.<br>- Hard to dynamic-generate complex search permutations. |
| **Native SQL Queries** | - Complete access to database-specific engines and performance tweaks. | - Breaks portability across databases.<br>- Bypasses Hibernate 1st/2nd level cache.<br>- Errors are only discovered at runtime. |

---

## 10. Database Schema (Hibernate Generated)

Based on the entities, Hibernate generates the following relational schemas:

### Users Table
```sql
CREATE TABLE users (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    name VARCHAR(255) NOT NULL,
    upi_id VARCHAR(255) NOT NULL UNIQUE,
    phone_number VARCHAR(255) NOT NULL UNIQUE,
    balance DOUBLE PRECISION NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id)
);
```

### Transactions Table
```sql
CREATE TABLE transactions (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    transaction_reference VARCHAR(255) NOT NULL UNIQUE,
    sender_upi_id VARCHAR(255) NOT NULL,
    receiver_upi_id VARCHAR(255) NOT NULL,
    amount DOUBLE PRECISION NOT NULL,
    transaction_fee DOUBLE PRECISION NOT NULL,
    status VARCHAR(255) NOT NULL CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED')),
    remarks VARCHAR(255),
    transaction_time TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id)
);
```

---

## 11. Run Instructions

### Prerequisites
- Java 21 JDK
- Maven 3.8+

### Step-by-Step Execution

1. **Clone/Navigate to Workspace**:
   ```bash
   cd d:/Airtribe/PayFlow
   ```
2. **Build and package the application**:
   ```bash
   mvn clean package
   ```
3. **Run the server**:
   ```bash
   mvn spring-boot:run
   ```
4. The server starts at `http://localhost:8080`.

### Accessing H2 Console
- URL: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:payflowdb`
- Username: `sa`
- Password: *(leave blank)*

---

## 12. cURL API Examples & Expected Responses

### 1. Register User
```bash
curl -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Rahul", "upiId": "rahul@upi", "phoneNumber": "9876543210", "balance": 1000.0}'
```
**Expected Response (201 Created)**:
```json
{
  "id": 1,
  "message": "User Registered Successfully"
}
```

### 2. Get User By ID
```bash
curl -X GET http://localhost:8080/users/1
```
**Expected Response (200 OK)**:
```json
{
  "id": 1,
  "name": "Rahul",
  "upiId": "rahul@upi",
  "phoneNumber": "9876543210",
  "balance": 1000.0,
  "active": true,
  "createdAt": "2026-05-31T21:00:00",
  "updatedAt": "2026-05-31T21:00:00"
}
```

### 3. Get All Users
```bash
curl -X GET http://localhost:8080/users
```
**Expected Response (200 OK)**:
```json
[
  {
    "id": 1,
    "name": "Rahul",
    "upiId": "rahul@upi",
    "phoneNumber": "9876543210",
    "balance": 1000.0,
    "active": true,
    "createdAt": "2026-05-31T21:00:00",
    "updatedAt": "2026-05-31T21:00:00"
  }
]
```

### 4. Search User By UPI ID
```bash
curl -X GET http://localhost:8080/users/upi/rahul@upi
```
**Expected Response (200 OK)**:
```json
{
  "id": 1,
  "name": "Rahul",
  "upiId": "rahul@upi",
  "phoneNumber": "9876543210",
  "balance": 1000.0,
  "active": true,
  "createdAt": "2026-05-31T21:00:00",
  "updatedAt": "2026-05-31T21:00:00"
}
```

### 5. Send Money
*(Assumes `priya@upi` is registered via `/users` beforehand)*
```bash
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"senderUpiId": "rahul@upi", "receiverUpiId": "priya@upi", "amount": 500.0, "remarks": "Dinner"}'
```
**Expected Response (200 OK)**:
```json
{
  "transactionReference": "TXN202605310001",
  "amount": 500.0,
  "status": "SUCCESS",
  "message": "Transaction Successful"
}
```

### 6. Get Transaction History
```bash
curl -X GET http://localhost:8080/transactions/user/rahul@upi
```
**Expected Response (200 OK)**:
```json
[
  {
    "transactionReference": "TXN202605310001",
    "amount": 500.0
  }
]
```

### 7. Wallet Statement API
```bash
curl -X GET http://localhost:8080/users/rahul@upi/statement
```
**Expected Response (200 OK)**:
```json
{
  "upiId": "rahul@upi",
  "currentBalance": 500.0,
  "totalSent": 500.0,
  "totalReceived": 0.0,
  "transactionCount": 1
}
```

### 8. Analytics API - Top Users
```bash
curl -X GET http://localhost:8080/analytics/top-users?limit=5
```
**Expected Response (200 OK)**:
```json
[
  {
    "id": 2,
    "name": "Priya",
    "upiId": "priya@upi",
    "phoneNumber": "9123456780",
    "balance": 1500.0,
    "active": true,
    "createdAt": "2026-05-31T21:02:00",
    "updatedAt": "2026-05-31T21:05:00"
  },
  {
    "id": 1,
    "name": "Rahul",
    "upiId": "rahul@upi",
    "phoneNumber": "9876543210",
    "balance": 500.0,
    "active": true,
    "createdAt": "2026-05-31T21:00:00",
    "updatedAt": "2026-05-31T21:05:00"
  }
]
```

### 9. Analytics API - Transaction Volume
```bash
curl -X GET http://localhost:8080/analytics/transaction-volume
```
**Expected Response (200 OK)**:
```json
{
  "today": 500.0,
  "month": 500.0
}
```

### 10. Insufficient Balance Error Response
*(If Rahul attempts to send 10000.0)*
```bash
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"senderUpiId": "rahul@upi", "receiverUpiId": "priya@upi", "amount": 10000.0, "remarks": "Rent"}'
```
**Expected Response (400 Bad Request)**:
```json
{
  "status": 400,
  "message": "Insufficient balance"
}
```

### 11. Validation Error Response
*(If client registers with invalid phone number)*
```bash
curl -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"name": "John", "upiId": "john@upi", "phoneNumber": "123", "balance": 100.0}'
```
**Expected Response (400 Bad Request)**:
```json
{
  "status": 400,
  "message": "Validation failed",
  "errors": {
    "phoneNumber": "Phone number must be exactly 10 digits"
  }
}
```
