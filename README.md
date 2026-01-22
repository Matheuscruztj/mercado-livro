# Mercado Livro API

Welcome to the **Mercado Livro (Book Market)** project! This is a RESTful API built with Kotlin and Spring Boot that simulates a book marketplace. It allows users to register, manage their books (as sellers), and purchase books (as buyers). The application features authentication, database migrations, and an event-driven architecture for purchase processing.

## 🚀 Technologies

*   **Language:** Kotlin (JVM 11)
*   **Framework:** Spring Boot 2.4.3
*   **Build Tool:** Gradle (Kotlin DSL)
*   **Database:** MySQL
*   **Migration:** Flyway
*   **Security:** Spring Security & JWT
*   **Documentation:** Swagger / Springfox
*   **Testing:** JUnit 5, Mockk

## 🛠️ Prerequisites

*   Java 11 JDK
*   Docker & Docker Compose (for running the database)

## 🏃 Getting Started

### 1. Database Setup

You need a running MySQL instance. You can use Docker to spin one up quickly:

```bash
docker run --name mercado-livro-db -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root -d mysql:8.0
```

Make sure to create the database schema if it doesn't exist (Flyway will handle table creation, but the database itself must exist):

```sql
CREATE DATABASE mercadolivro;
```

*Note: Check `src/main/resources/application.yml` (or environment-specific files) for the configured database credentials.*

### 2. Run the Application

You can run the application using Gradle:

```bash
./gradlew bootRun
```

### 3. Access Documentation

Once the application is running, you can access the Swagger UI documentation at:

```
http://localhost:8080/swagger-ui.html
```

## ⚙️ Configuration & Profiles

The application uses Spring Profiles to manage different environments.

*   **Default Profile:** `dev`
*   **Configuration File:** `src/main/resources/application.yml`

To customize database credentials or JWT settings, you can modify `application.yml` or override them with environment variables.

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/mercadolivro
    username: root
    password: root
jwt:
  secret: your-secret-key
  expiration: 86400000 # 1 day
```

## 🔐 Authentication & Security

The API is secured using **JWT (Json Web Token)**.

*   **Public Endpoints:**
    *   `POST /customers` (User Registration)
    *   `GET /books` (Browse Books)
    *   Swagger UI
*   **Protected Endpoints:** All other endpoints require a valid JWT token in the `Authorization` header.
*   **Admin Endpoints:** Routes starting with `/admin/**` require the `ADMIN` role.

### How to Authenticate

1.  **Login:** Send a POST request to `/login` (default Spring Security route) with your email and password.
2.  **Get Token:** The response header `Authorization` will contain the Bearer token.
3.  **Use Token:** Include the header `Authorization: Bearer <token>` in subsequent requests.

## ⚠️ Error Handling

The API uses a standardized error response format for all exceptions.

**Structure:**
```json
{
  "httpCode": 400,
  "message": "Error description",
  "internalCode": "ML-001",
  "errors": []
}
```

*   **404 Not Found:** Resource not found (e.g., User or Book ID).
*   **400 Bad Request:** Invalid business logic (e.g., trying to sell a deleted book).
*   **422 Unprocessable Entity:** Validation errors (e.g., invalid email format).
*   **403 Forbidden:** Insufficient permissions.

## 🏗️ Architecture Diagrams

### C4 Context Diagram

This diagram shows the high-level context of the Mercado Livro system.

```mermaid
C4Context
    title System Context diagram for Mercado Livro

    Person(customer, "Customer", "A user of the platform (buyer/seller)")
    System(api, "Mercado Livro API", "Allows customers to manage books and purchases")
    SystemDb(db, "MySQL Database", "Stores user, book, and purchase data")

    Rel(customer, api, "Uses", "HTTPS/JSON")
    Rel(api, db, "Reads/Writes", "JDBC")
```

### C4 Container Diagram

A closer look at the API internal structure.

```mermaid
C4Container
    title Container diagram for Mercado Livro API

    Person(customer, "Customer", "User")
    
    Container_Boundary(api, "API Application") {
        Component(controller, "Controllers", "Spring MVC", "Handles HTTP requests (Admin, Book, Customer, Purchase)")
        Component(security, "Security Filter", "Spring Security", "Handles Auth & JWT Validation")
        Component(service, "Services", "Spring Service", "Business Logic (BookService, CustomerService, PurchaseService)")
        Component(domain, "Domain Model", "Kotlin Data Classes", "Entities (Book, Customer, Purchase)")
        Component(repo, "Repositories", "Spring Data JPA", "Data Access Layer")
        Component(events, "Event Listeners", "Spring Events", "Async Purchase Processing (NFE, Status Update)")
    }
    
    SystemDb(db, "MySQL Database", "Relational Database")

    Rel(customer, controller, "Makes API calls to", "JSON/HTTPS")
    Rel(controller, service, "Calls")
    Rel(service, repo, "Uses")
    Rel(repo, db, "Reads/Writes", "Hibernate/JDBC")
    Rel(service, events, "Publishes Events")
```

### Entity Relationship Diagram (ERD)

The data model showing relationships between Customers, Books, and Purchases.

```mermaid
erDiagram
    CUSTOMER ||--o{ BOOK : "owns/sells"
    CUSTOMER ||--o{ PURCHASE : "makes"
    PURCHASE }|--|{ BOOK : "contains"
    CUSTOMER ||--o{ CUSTOMER_ROLE : "has"

    CUSTOMER {
        int id PK
        string name
        string email
        string status
        string password
    }

    BOOK {
        int id PK
        string name
        decimal price
        string status
        int customer_id FK
    }

    PURCHASE {
        int id PK
        string nfe
        decimal price
        datetime created_at
        int customer_id FK
    }

    CUSTOMER_ROLE {
        int customer_id FK
        string role
    }
```

### Purchase Flow Sequence

This diagram illustrates the event-driven flow when a purchase is made.

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Controller as PurchaseController
    participant Service as PurchaseService
    participant Repo as PurchaseRepository
    participant Publisher as ApplicationEventPublisher
    participant Listener1 as GenerateNfeListener
    participant Listener2 as UpdateSoldBookListener

    User->>Controller: POST /purchases
    Controller->>Service: create(purchaseModel)
    Service->>Repo: save(purchaseModel)
    Repo-->>Service: savedPurchase
    Service->>Publisher: publishEvent(PurchaseEvent)
    
    par Async Processing
        Publisher->>Listener1: onApplicationEvent(PurchaseEvent)
        Listener1->>Listener1: Generate NFE (Logic)
    and
        Publisher->>Listener2: onApplicationEvent(PurchaseEvent)
        Listener2->>Listener2: Update Book Status to SOLD
    end
    
    Service-->>Controller: void
    Controller-->>User: 201 Created
```
