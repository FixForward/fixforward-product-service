# FixForward Product Service

The Product Service manages customer-owned product records and their Digital Product Passports. It stores product identity, category/model references, warranty details, and references to lifecycle/repair history maintained by other FixForward services.

## Technology

- Java 21, Spring Boot 4.2, Maven
- PostgreSQL 16, Spring Data JPA, Hibernate and Flyway
- Spring Security OAuth2 Resource Server
- Identity Service RS256 JWT validation through JWKS
- Jakarta Bean Validation, Spring MVC and Actuator
- Docker and GitHub Actions

## Local prerequisites

- Java 21
- Docker (required for Testcontainers integration tests)
- PostgreSQL, or the project Docker network/database
- Node.js and Newman (only for Postman collection execution)

Clone the repository and create a local `.env` from `.env.example`. Never commit `.env` or real credentials.

## Configuration

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` | JDBC URL for Product Service PostgreSQL | `jdbc:postgresql://localhost:5432/fixforward_product_db` |
| `DB_USERNAME` / `DB_PASSWORD` | Database credentials | local defaults / required password |
| `JWT_JWKS_URI` | Identity Service JWKS endpoint | `http://localhost:8080/oauth2/jwks` |
| `JWT_ISSUER` | Expected JWT issuer | `http://localhost:8080` |
| `JWT_AUDIENCE` | Expected JWT audience | `fixforward-api` |
| `JWT_LEGACY_HS256_ENABLED` | Explicit legacy HS256 compatibility switch | `false` |
| `JWT_SECRET` | Base64 HS256 secret, read only when legacy HS256 is enabled | empty |

**Production authentication:** Customer tokens are expected to be RS256 tokens issued by Identity Service. Product Service retrieves public signing keys from `JWT_JWKS_URI` and validates signature, issuer, audience and standard token time claims. Keep `JWT_LEGACY_HS256_ENABLED=false`; do not copy Identity's private signing key or signing secret into Product Service.

For a Product Service container, `localhost` refers to the Product Service container itself. Set `JWT_JWKS_URI` and `JWT_ISSUER` to the reachable Identity Service hostname on the shared Docker network, for example `http://fixforward-identity-service:8080/oauth2/jwks` and `http://fixforward-identity-service:8080` if that is the actual container DNS name.

The Postman collection currently creates synthetic HS256 tokens for isolated local/CI API regression. To run that collection against a local instance, explicitly set `JWT_LEGACY_HS256_ENABLED=true` and a synthetic Base64-encoded 32-byte `JWT_SECRET` in the local test environment only. Never enable this compatibility mode in production. The GitHub Actions workflow sets it only for the CI job.

## Database and migrations

Flyway migrations are in `src/main/resources/db/migration`. They create the products, categories, brands, models, warranty columns and product-history reference schema. Hibernate uses `ddl-auto=validate`; schema changes belong in new Flyway migrations, not automatic Hibernate DDL.

## Run locally

```powershell
.\\mvnw.cmd --batch-mode clean verify
.\\mvnw.cmd spring-boot:run
```

The service listens on port `8082`. Health check:

```http
GET http://localhost:8082/actuator/health
```

## REST API

Base path: `/api/products`. All product resources require a valid customer JWT. The customer UUID is taken from the token's `userId` claim; clients cannot choose or override the owner ID in the request body.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/products` | Register a product |
| GET | `/api/products` | List products owned by the authenticated customer, newest first |
| GET | `/api/products/{productId}` | Retrieve an owned product |
| PUT | `/api/products/{productId}` | Update an owned product |
| GET | `/api/products/{productId}/passport` | Retrieve product details and history references |
| POST | `/api/products/{productId}/history` | Add a history reference to an owned product |
| GET | `/api/products/{productId}/history` | Retrieve history references for an owned product |

Send the access token as:

```http
Authorization: Bearer <Identity-Service-access-token>
```

Product registration/update accepts product name, description, serial number, optional category/model IDs, and optional warranty start/end dates, provider and status. Category/model IDs must refer to active records. Warranty end date cannot precede the start date, and serial numbers are unique.

History records store a type, reference UUID, source service and optional description. They are references to records owned by other services; the Product Service does not copy those services' full records. All history writes and reads verify product ownership.

### Ownership and access control

- Only tokens with the `ROLE_CUSTOMER` authority can access product endpoints.
- The authenticated `userId` claim is used for every product list, lookup and update.
- `GET /api/products` returns only records belonging to the authenticated customer; the client cannot provide a customer ID or broaden the query.
- Product, passport and history operations use customer-scoped repository lookups; another customer's product is returned as not found.
- Validation failures return HTTP 400, missing resources return HTTP 404, and unexpected server failures return a generic HTTP 500 response.

## Automated tests and Postman

Run all unit and integration tests:

```powershell
.\\mvnw.cmd --batch-mode clean verify
```

The suite includes Mockito service tests, MockMvc controller/security tests and PostgreSQL Testcontainers tests. Database integration tests execute Flyway migrations, validate Hibernate mappings, persist product/history data, verify customer-scoped access and exercise the unique serial-number constraint. Docker must be running for Testcontainers.

Import:
- `postman/FixForward-Product-Service.postman_collection.json`
- `postman/FixForward-Product-Service.postman_environment.json`

The collection covers health, registration, duplicate serial rejection, invalid input, retrieval, update, Passport, history create/read, unknown product, missing authentication, provider-role denial and cross-customer isolation. It uses synthetic test identities and a test database only.

Run Newman after configuring the local test-only HS256 compatibility switch described above:

```powershell
npm install --global newman
newman run postman/FixForward-Product-Service.postman_collection.json --environment postman/FixForward-Product-Service.postman_environment.json
```

## Docker

Build the application JAR and image:

```powershell
.\\mvnw.cmd --batch-mode clean package
docker build -t fixforward-product-service:local .
```

The supplied `docker-compose.yml` expects the existing external network `fixforward-infrastructure_default`, a PostgreSQL service reachable as `postgres`, and a configured `.env` file. Set the Identity JWKS URI/issuer to the Identity Service's reachable container DNS name. Docker image publishing and deployment are outside this service's CI workflow.

## GitHub Actions CI

`.github/workflows/product-service-ci.yml` runs on pull requests to `main`, pushes to `main`, `feature/**`, `bugfix/**`, `fix/**` and `test/**`, and manual dispatch. It runs Maven unit and PostgreSQL integration tests, builds the Docker image, validates Docker Compose, starts the service and executes the Postman collection through Newman. CI uses synthetic credentials and does not publish or deploy an image.


## Internal provider product snapshot (R9)

Matching Service may call `GET /internal/v1/products/{productId}/provider-snapshot` using an Identity-issued machine token with `SCOPE_matching.read`. The response includes product name/description, category, brand/model and warranty dates/provider/status. It deliberately excludes customer identity and serial number. The caller must first confirm that the provider is a persisted eligible candidate for the repair request. Enable the internal resource server and configure the Identity JWKS URI, issuer and `fixforward-internal-services` audience in deployed environments.
