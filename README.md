# ProductService

ProductService is a Spring Boot backend for product management, developed as a
professional Java backend portfolio project.

It provides a versioned REST API for products with CRUD operations and
paginated listing, persists data in PostgreSQL with versioned Flyway
migrations, validates input at the API boundary and in the domain, returns
errors using RFC 9457 `ProblemDetail` responses, and exposes OpenAPI 3.1
documentation with Swagger UI.

## Technology stack

- Java 25
- Spring Boot 4.2.0
- Maven Wrapper 3.10.2
- PostgreSQL
- Spring Data JPA / Hibernate
- Bean Validation
- Flyway
- springdoc-openapi 3.3.1 (OpenAPI 3.1 and Swagger UI)
- Lombok

## Prerequisites

- JDK 25 (Temurin is recommended)
- PowerShell on Windows, or an equivalent shell
- PostgreSQL 18 (or a compatible PostgreSQL version) running locally or
  reachable through a connection URL

Java 25 is the minimum version required by the build. The Maven Enforcer rule
uses the range `[25,)`, so newer compatible JDK versions are also accepted.
Compiling the project only requires a compatible JDK; a running database is not
required for compilation.

## Configure Java 25 on Windows

No permanent Windows environment variable change is required. Configure
`JAVA_HOME` for the current PowerShell session only:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.0.36-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Verify which JDK the Maven Wrapper uses:

```powershell
.\mvnw.cmd -version
```

The output must report Java 25. This setting affects only the current terminal
process and its child processes. Do not use `setx` or the Windows System
Properties dialog for project-specific configuration.

If the JDK is installed in a different location, list the available
installations:

```powershell
Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory
where.exe java
```

## Database setup

The application uses these environment variables:

| Variable | Default | Purpose |
|---|---|---|
| `PRODUCT_DB_URL` | `jdbc:postgresql://localhost:5432/product_service` | Application database JDBC URL |
| `PRODUCT_DB_USERNAME` | `postgres` | Database user |
| `PRODUCT_DB_PASSWORD` | empty | Database password (never commit a real value) |
| `PRODUCT_TEST_DB_URL` | `jdbc:postgresql://localhost:5432/product_service_test` | Test database JDBC URL |

Create the databases once in your local PostgreSQL instance:

```powershell
psql -U postgres -c "CREATE DATABASE product_service;"
psql -U postgres -c "CREATE DATABASE product_service_test;"
```

Configure credentials for the current PowerShell session only:

```powershell
$env:PRODUCT_DB_USERNAME = "postgres"
$env:PRODUCT_DB_PASSWORD = "<your-local-postgres-password>"
```

Flyway creates and updates the `products` table on startup from
`src/main/resources/db/migration`. Hibernate runs with `ddl-auto=validate`, so
the schema must come from migrations. No credentials or local configuration
files are committed to this repository; `.env` and
`application-local.properties` are gitignored.

## Build

```powershell
.\mvnw.cmd -B clean compile
```

The Maven Enforcer plugin validates that Maven is running on Java 25 or newer
and fails with an actionable message when it is not.

## Tests

With the database environment variables configured as shown above:

```powershell
.\mvnw.cmd -B test
```

The suite contains:

- domain unit tests for product invariants;
- service unit tests with a mocked repository, including pagination limits and
  ordering;
- web slice tests for HTTP status, JSON responses, validation, pagination and
  error handling;
- integration tests covering the full CRUD flow and paginated listing against
  the local `product_service_test` database with Flyway and Hibernate
  validation;
- OpenAPI integration tests for the generated JSON/YAML documents and Swagger
  UI.

Integration tests require the test database to exist. Docker is not required.

## Continuous integration

The GitHub Actions workflow in `.github/workflows/ci.yml` runs on pushes to
`main`, on pull requests targeting `main`, and on manual dispatch. The `build`
job runs on `ubuntu-latest` and:

- checks out the repository and installs Temurin JDK 25 with Maven caching;
- starts a `postgres:18` service container with the `product_service_test`
  database and waits for it to become healthy;
- runs `./mvnw -B clean verify` with the test database environment variables.

The PostgreSQL credentials in the workflow are ephemeral values for the CI
service container only. No repository secrets are required. The workflow is
validated when it runs on GitHub; it cannot be executed by the local Maven
build.

## API documentation (OpenAPI and Swagger)

With the application running locally, the API documentation is available at:

| Resource | URL |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui/index.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| OpenAPI YAML | `http://localhost:8080/v3/api-docs.yaml` |

The specification is generated from the controllers, DTOs and annotations, and
documents endpoints, pagination parameters, schemas and `ProblemDetail` error
responses. These endpoints are enabled by default for local development and
have no authentication, like the rest of the current API. To disable them in
an exposed environment, set:

```properties
springdoc.api-docs.enabled=false
springdoc.swagger-ui.enabled=false
```

or the equivalent environment variables `SPRINGDOC_API_DOCS_ENABLED=false` and
`SPRINGDOC_SWAGGER_UI_ENABLED=false`.

## Run the application

With Java 25 and the database environment variables configured:

```powershell
.\mvnw.cmd -B spring-boot:run
```

The application starts on port 8080 by default. Flyway applies pending
migrations automatically on startup.

## API endpoints

Base path: `/api/v1/products`.

| Method | Path | Description | Success |
|---|---|---|---|
| `POST` | `/api/v1/products` | Create a product | `201 Created`, `Location` header and product body |
| `GET` | `/api/v1/products` | List products (paginated) | `200 OK` and page body |
| `GET` | `/api/v1/products/{id}` | Find a product by ID | `200 OK` and product body |
| `PUT` | `/api/v1/products/{id}` | Replace a product completely | `200 OK` and updated product body |
| `DELETE` | `/api/v1/products/{id}` | Delete a product | `204 No Content` |

### Listing products

`GET /api/v1/products` returns products ordered by `id` ascending.

| Query parameter | Default | Constraints |
|---|---|---|
| `page` | `0` | Zero-based page index, at least `0` |
| `size` | `20` | Between `1` and `100` |

Example response:

```json
{
  "content": [
    {
      "id": 1,
      "name": "Keyboard",
      "description": "Mechanical keyboard",
      "price": 199.90,
      "stock": 10
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

Requesting a page beyond the last page returns `200 OK` with an empty
`content` array and the real totals. Invalid `page` or `size` values return
`400 Bad Request` with a `ProblemDetail` body; non-numeric values use the same
status.

### Product fields

| Field | Type | Validation |
|---|---|---|
| `name` | string | Required, not blank, at most 100 characters |
| `description` | string or null | At most 500 characters |
| `price` | decimal | Required, at least `0.01`, at most 8 integer digits and 2 decimal places |
| `stock` | integer | Required, zero or greater |

Unknown JSON fields are rejected.

### Examples

Create:

```powershell
curl.exe -i -X POST "http://localhost:8080/api/v1/products" `
  -H "Content-Type: application/json" `
  -d '{"name":"Keyboard","description":"Mechanical keyboard","price":199.90,"stock":10}'
```

List:

```powershell
curl.exe -i "http://localhost:8080/api/v1/products?page=0&size=20"
```

Find:

```powershell
curl.exe -i "http://localhost:8080/api/v1/products/1"
```

Update:

```powershell
curl.exe -i -X PUT "http://localhost:8080/api/v1/products/1" `
  -H "Content-Type: application/json" `
  -d '{"name":"Mechanical Keyboard","description":"Updated","price":249.50,"stock":7}'
```

Delete:

```powershell
curl.exe -i -X DELETE "http://localhost:8080/api/v1/products/1"
```

### Error responses

Errors use `application/problem+json` with RFC 9457 fields (`status`, `title`,
`detail`, `instance`). Validation failures return `400` and include an `errors`
array with field names and messages. Invalid pagination parameters return
`400` with title `Invalid pagination parameters`. Not-found resources return
`404`, malformed or invalid input returns `400`, domain invariant failures
return `422`, and integrity conflicts return `409`. Unexpected failures return
`500` with a generic message; stack traces and database details are not exposed
to clients.

Example validation error:

```json
{
  "type": "about:blank",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid",
  "instance": "/api/v1/products",
  "errors": [
    {"field": "name", "message": "must not be blank"},
    {"field": "price", "message": "must be greater than or equal to 0.01"}
  ]
}
```

## Architecture

```text
com.rayssa.product_service
├── api
│   ├── ProductController.java
│   ├── ApiExceptionHandler.java
│   ├── OpenApiConfig.java
│   └── dto
│       ├── CreateProductRequest.java
│       ├── UpdateProductRequest.java
│       ├── ProductResponse.java
│       └── PageResponse.java
├── application
│   ├── ProductService.java
│   └── exception
│       └── InvalidPaginationException.java
├── domain
│   ├── Product.java
│   └── exception
│       ├── InvalidProductException.java
│       └── ProductNotFoundException.java
└── infrastructure
    └── persistence
        └── ProductRepository.java
```

- `api` handles HTTP, DTO validation and error translation.
- `application` coordinates transactions and use cases.
- `domain` holds the `Product` entity and its invariants; it does not depend on
  HTTP or Spring Data.
- `infrastructure` contains the Spring Data JPA repository.

## Security notes

- This project currently has no authentication or authorization. It is intended
  for local development and study; do not expose it publicly as-is.
- Database credentials are supplied through environment variables and are not
  committed.
- Input is validated with Bean Validation and domain invariants; JPA uses
  parameterized persistence, and error responses avoid exposing internal
  details.
- Pagination size is capped at 100 and ordered only by the fixed `id` field.
- OpenAPI/Swagger endpoints are enabled for local development; disable them in
  exposed environments.
- Rate limiting, CORS policy, authentication and production hardening are
  outside the current scope.
