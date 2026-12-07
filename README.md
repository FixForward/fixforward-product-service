# FixForward Product Service

The FixForward Product Service is a Spring Boot microservice responsible for product management within the FixForward platform.

It manages product records, customer product ownership, product categories, warranty information, Digital Product Passports, and product history references.

## 1. Technology Stack

| Component | Technology |
|---|---|
| Programming Language | Java 21 |
| Framework | Spring Boot 4.2.0 |
| Build Tool | Maven |
| Database | PostgreSQL 16 |
| ORM | Spring Data JPA / Hibernate |
| Database Migrations | Flyway |
| Authentication | Spring Security OAuth2 Resource Server / JWT |
| API | Spring MVC REST |
| Validation | Jakarta Bean Validation |
| Health Monitoring | Spring Boot Actuator |
| Containerization | Docker |

## 2. Prerequisites

Ensure the following are installed:

- Java 21
- Docker Desktop
- Git
- Maven (optional, as the Maven Wrapper is included)

A PostgreSQL database named `fixforward_product_db` must be available for local execution.

For Docker execution, the existing FixForward infrastructure network and PostgreSQL container must be running.

## 3. Project Structure

```text
fixforward-product-service/
│
├── .github/
│   └── ISSUE_TEMPLATE/
│
├── .mvn/
│   └── wrapper/
│
├── src/
│   ├── main/
│   │   ├── java/com/fixforward/product/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── repository/
│   │   │   ├── service/
│   │   │   └── FixforwardProductServiceApplication.java
│   │   │
│   │   └── resources/
│   │       ├── db/migration/
│   │       └── application.properties
│   │
│   └── test/
│
├── .dockerignore
├── .env.example
├── docker-compose.yml
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## 4. Environment Configuration

The application reads configuration from environment variables and optionally imports a local `.env` file.

Create a `.env` file in the project root using `.env.example` as a reference.

Example configuration:

```properties
DB_URL=jdbc:postgresql://localhost:5433/fixforward_product_db
DB_USERNAME=product_service_user
DB_PASSWORD=replace_with_your_database_password
JWT_SECRET=replace_with_your_jwt_secret
```

**Important:**

- Use the actual database credentials configured in your local environment.
- The example port `5433` assumes the local Docker PostgreSQL host mapping used in the development environment.
- Never commit `.env` or real credentials to Git.
- Configure `JWT_SECRET` with the same signing secret used by the Identity Service.

## 5. Database Configuration

The service uses PostgreSQL for persistent product data.

Default application configuration:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/fixforward_product_db}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.hibernate.ddl-auto=validate

spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
```

### Flyway Migrations

Flyway manages database schema changes.

Migration scripts are stored in:

```text
src/main/resources/db/migration/
```

At application startup:

1. Flyway validates the migration history.
2. Pending migrations are applied.
3. Hibernate validates the entity mappings against the database schema.

Hibernate is configured with `ddl-auto=validate`, so it does not automatically create or modify database tables.

## 6. Running Locally

Navigate to the project directory:

```powershell
cd fixforward-product-service
```

### Build the application

```powershell
.\mvnw.cmd clean package
```

### Run tests

```powershell
.\mvnw.cmd test
```

### Start the application

```powershell
.\mvnw.cmd spring-boot:run
```

The service runs at:

```text
http://localhost:8082
```

## 7. REST API Endpoints

Base path:

```text
/api/products
```

All Product Service endpoints require a valid JWT Bearer token.

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| POST | `/api/products` | Register a product | 201 Created |
| GET | `/api/products/{productId}` | Retrieve a product | 200 OK |
| PUT | `/api/products/{productId}` | Update a product | 200 OK |
| GET | `/api/products/{productId}/passport` | Retrieve a product passport | 200 OK |
| POST | `/api/products/{productId}/history` | Add a product history reference | 201 Created |
| GET | `/api/products/{productId}/history` | Retrieve product history references | 200 OK |

### Authentication

Include the JWT access token in the Authorization header:

```http
Authorization: Bearer <access_token>
```

The service extracts the customer UUID from the `userId` claim in the JWT.

Product operations use this customer identity to enforce ownership through the service layer.

Obtain an access token through the FixForward Identity Service.

## 8. Health Monitoring

Spring Boot Actuator exposes the health endpoint:

```http
GET /actuator/health
```

Local URL:

```text
http://localhost:8082/actuator/health
```

A healthy application returns:

```json
{
  "status": "UP"
}
```

## 9. Docker Execution

The Product Service supports Docker-based execution.

### Prerequisites

Before starting the Product Service container:

- Docker Desktop must be running.
- The FixForward PostgreSQL container must be running.
- The shared Docker network `fixforward-infrastructure_default` must exist.
- The Product Service `.env` file must be configured.

### Build the application JAR

The current Docker workflow builds the application

## 8. Automated testing and API verification (K2.14–K2.15)

### Automated tests

Run the full suite:

```powershell
.\mvnw.cmd --batch-mode clean verify
```

The suite includes Mockito-based service tests, MockMvc controller/security tests, and PostgreSQL Testcontainers integration tests. The database-backed tests execute Flyway migrations, validate Hibernate mappings, persist products and history references, verify owner-scoped queries, and check the unique serial-number constraint. Docker is required for Testcontainers.

### Postman API tests

Import `postman/FixForward-Product-Service.postman_collection.json` and `postman/FixForward-Product-Service.postman_environment.json`. Set `baseUrl` and set `jwtSecret` to the Base64-encoded HS256 secret configured as `JWT_SECRET`. The collection creates short-lived synthetic customer and provider JWTs in the Postman sandbox; no real customer token is needed. Use only a local/test database and synthetic data.

Run the collection in order. Registration saves its returned product ID for subsequent retrieval, update, Passport and history requests. Coverage includes registration, duplicate serial rejection, validation, retrieval, update, Passport, history, unknown product, missing authentication, provider-role denial and cross-customer isolation.

To run with Newman:

```powershell
npm install --global newman
newman run postman/FixForward-Product-Service.postman_collection.json --environment postman/FixForward-Product-Service.postman_environment.json --env-var "jwtSecret=$env:JWT_SECRET"
```

### Docker and CI (K2.16)

```powershell
.\mvnw.cmd --batch-mode clean package
docker build -t fixforward-product-service:local .
```

The `.github/workflows/product-service-ci.yml` workflow runs Maven verification (including PostgreSQL Testcontainers tests), builds the Docker image, starts the service against a PostgreSQL service container, and runs the Postman collection through Newman. It runs on pull requests to `main`, pushes to `main`, `feature/**`, `bugfix/**` and `test/**`, and manual dispatch. CI uses synthetic test credentials and builds, but does not publish, the Docker image.
