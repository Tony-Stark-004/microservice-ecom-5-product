# Product Service

> Product catalogue management for the e-commerce platform.  
> Stores and serves all product data — queried by the Order Service when creating orders.

---

## Why This Service Exists

Product data needs its own service because:
1. It has a well-defined relational schema (products have fixed fields: name, price, stock, category)
2. It is **read by multiple services** (Order Service checks price and availability) without those services needing to own the data
3. Product catalogue operations (search, update stock, add/remove products) scale independently from order processing

**Owning your data** is a core microservices principle — Order Service never writes to the product database directly. It calls this API.

---

## Role in the System

```
API Gateway  ──JWT──►  Product Service :8081
                              │
                              ▼
                          PostgreSQL
                          (productdb)

Also called by:
  Order Service ──► GET /api/products/{id}   (validate product + get price)
  Order Service ──► PUT /api/products/{id}/stock  (reserve/update stock)

Config & Discovery:
  Product Service ──► Config Server :8079  (datasource URL, RabbitMQ)
  Product Service ──► Eureka :8061         (registers as "product-service")
  Product Service ──► Zipkin :9411         (distributed tracing)
  Product Service ──► Prometheus :9090     (metrics)
```

---

## Tech Stack

| Package | Purpose | Why This Choice |
|---|---|---|
| `spring-boot-starter-data-jpa` + Hibernate | ORM for PostgreSQL | Products have a fixed, relational schema — JPA with Hibernate is the natural fit; provides entity mapping, CRUD repositories |
| `postgresql` | Relational database driver | ACID-compliant, production-grade database for product inventory data |
| `spring-boot-starter-web` | REST API | Standard Spring MVC |
| `spring-cloud-starter-config` | Fetches datasource credentials from Config Server | DB URL and credentials never hardcoded |
| `spring-cloud-starter-netflix-eureka-client` | Registers as `product-service` in Eureka | Gateway and Order Service discover this by name (`lb://product-service`) |
| `spring-cloud-starter-bus-amqp` | Config live-refresh via RabbitMQ | Hot-reload config changes without restart |
| `spring-cloud-starter-loadbalancer` | Client-side load balancing | Enables `lb://` prefix in other services calling this one |
| `micrometer-registry-prometheus` | Metrics at `/actuator/prometheus` | Prometheus scrapes JVM heap, HTTP request rates, DB connection pool stats |
| `micrometer-tracing-bridge-brave` + `zipkin-reporter-brave` | Distributed tracing | Each product API call is visible in Zipkin, linked to the originating order request |
| `h2` _(test scope)_ | In-memory DB for tests | Fast unit/integration tests without needing a real PostgreSQL instance |
| `lombok` | Reduces boilerplate | Cleaner entity and DTO classes |

---

## Domain Model

```
Product
 ├── id              (Long, auto-increment)
 ├── name            (String)
 ├── description     (String)
 ├── price           (BigDecimal)
 ├── stockQuantity   (Integer)
 └── category        (String)
```

---

## API Documentation (Swagger UI)

Interactive docs are served by **springdoc-openapi** and available as soon as the service is running.

| URL | Description |
|---|---|
| `http://localhost:8081/swagger-ui/index.html` | Swagger UI — try endpoints directly in the browser |
| `http://localhost:8081/v3/api-docs` | Raw OpenAPI 3.0 JSON spec |

> The UI includes a **Bearer token** auth button. Paste the JWT from Keycloak to authorise all requests.

---

## API Endpoints

| Method | Path | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/products` | List all products | No |
| `GET` | `/api/products/{id}` | Get product by ID | No |
| `POST` | `/api/products` | Create a new product | Yes (JWT, ADMIN) |
| `PUT` | `/api/products/{id}` | Update product details | Yes (JWT, ADMIN) |
| `DELETE` | `/api/products/{id}` | Delete a product | Yes (JWT, ADMIN) |
| `PUT` | `/api/products/{id}/stock` | Update stock quantity | Yes (internal service call) |

---

## Database Schema

```sql
CREATE TABLE product (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    price           NUMERIC(10,2) NOT NULL,
    stock_quantity  INTEGER NOT NULL DEFAULT 0,
    category        VARCHAR(100)
);
```

Managed by Hibernate (`ddl-auto: update`) — schema is created/updated automatically on startup.

---

## Environment Variables

| Variable | Description |
|---|---|
| `SPRING_CONFIG_IMPORT` | Config Server URL |
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC URL (e.g. `jdbc:postgresql://product-db:5432/productdb`) |
| `SPRING_DATASOURCE_USERNAME` | DB username |
| `SPRING_DATASOURCE_PASSWORD` | DB password |
| `RABBITMQ_HOST` / `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | RabbitMQ for config bus |

---

## Getting Started

### Workspace Layout

Clone **all repos into the same parent folder** — the deploy repo's `docker-compose.yml` and override file use relative paths between siblings.

```
ecom/                        ← create this folder, clone everything inside
├── ecom-deploy/             ← orchestration hub (docker-compose, Jenkins, observability)
├── configserver/
├── servicediscovery/
├── user/
├── product/                 ← YOU ARE HERE  ✦
├── order/
├── notification/
└── apigateway/
```

### Step 1 — Clone all repos

```bash
mkdir ecom && cd ecom

git clone https://github.com/<you>/microservice-ecom-0-deploy.git        ecom-deploy
git clone https://github.com/<you>/microservice-ecom-1-configserver.git  configserver
git clone https://github.com/<you>/microservice-ecom-2-servicediscovery.git servicediscovery
git clone https://github.com/<you>/microservice-ecom-3-apigateway.git    apigateway
git clone https://github.com/<you>/microservice-ecom-4-user.git          user
git clone https://github.com/<you>/microservice-ecom-5-product.git       product
git clone https://github.com/<you>/microservice-ecom-6-order.git         order
git clone https://github.com/<you>/microservice-ecom-7-notification.git  notification
```

### Step 2 — Run the full stack (recommended)

The easiest way is to run everything via Docker Compose from `ecom-deploy/`:

```bash
cd ecom-deploy
cp .env.example .env        # fill in all <REQUIRED> values
docker compose up --build   # builds all 7 service images from source
```

See `ecom-deploy/README.md` for the complete step-by-step guide.

---

### Run Product Service standalone (without Docker)

#### Step 3 — Set up environment

```bash
cd product
cp .env.example .env
```

Edit `.env` and fill in:

| Variable | Value |
|---|---|
| `SPRING_CONFIG_IMPORT` | `optional:configserver:http://localhost:8079` |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/productdb` |
| `SPRING_DATASOURCE_USERNAME` | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | your PostgreSQL password |
| `RABBITMQ_HOST` | `localhost` |
| `RABBITMQ_USERNAME` | `guest` |
| `RABBITMQ_PASSWORD` | `guest` |

#### Step 4 — Prerequisites (start in this order)

| # | Service | How to start |
|---|---|---|
| 1 | RabbitMQ | `docker run -d --name rabbitmq -p 5672:5672 rabbitmq:3-management` |
| 2 | PostgreSQL | `docker run -d --name product-db -p 5432:5432 -e POSTGRES_DB=productdb -e POSTGRES_PASSWORD=yourpassword postgres:16` |
| 3 | Config Server | `cd ../configserver && ./mvnw spring-boot:run` |
| 4 | Service Discovery | `cd ../servicediscovery && ./mvnw spring-boot:run` |

#### Step 5 — Start Product Service

```bash
./mvnw spring-boot:run
```

Hibernate creates the `product` table automatically on first startup (`ddl-auto: update`).

#### Step 6 — Test it

```bash
# Add a product (requires JWT when going through gateway; no auth direct to service)
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop","price":75000,"stockQuantity":10,"category":"Electronics"}'

# Get all products
curl http://localhost:8081/api/products

# Swagger UI
open http://localhost:8081/swagger-ui/index.html
```

---

## Port & Database

| Port | Purpose |
|---|---|
| `8081` | HTTP REST API |

| Database | Name | Notes |
|---|---|---|
| PostgreSQL | `productdb` | Relational store, Hibernate-managed schema |

---

## Portfolio Notes

This service demonstrates:
- **Spring Data JPA + Hibernate** — relational data persistence with ORM
- **PostgreSQL** — production-grade relational database
- **RESTful API design** — standard CRUD with proper HTTP methods
- **Eureka service registration** — other services call this by name, not IP
- **Config Server integration** — zero hardcoded credentials
- **Prometheus + Zipkin observability** — metrics and distributed tracing
- **Test isolation** — H2 in-memory database for unit tests, real PostgreSQL for production
