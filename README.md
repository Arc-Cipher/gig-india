# GigIndia Backend (Spring Boot + PostgreSQL + Redis)

REST API and STOMP/WebSocket backend for the GigIndia freelance marketplace.

## Prerequisites
- Java 21
- Docker Desktop (for local PostgreSQL 16 + Redis 7)

## Local Setup

1. **Start PostgreSQL and Redis:**
   ```bash
   docker compose up -d
   ```

2. **Create a `.env` file** from `.env.example` (never commit `.env`):
   ```bash
   cp .env.example .env
   ```
   Generate a fresh 32+ byte JWT secret:
   ```bash
   openssl rand -base64 32
   ```
   Fill in `SPRING_DATASOURCE_PASSWORD=gig`, `JWT_SECRET`, and your Cloudinary / Razorpay test keys.

3. **Run in `dev` profile** (enables Swagger, SQL logging, demo seed accounts in `data.sql`, and local test payments):
   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```

4. **Run unit tests:**
   ```bash
   ./mvnw "-Dtest=!AppApplicationTests" test
   ```

## Environment Variables

| Variable | Description | Example / Default |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile (`dev` or `prod`) | `prod` |
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://...` |
| `SPRING_DATASOURCE_USERNAME` | PostgreSQL username | `gig` |
| `SPRING_DATASOURCE_PASSWORD` | PostgreSQL password | *(required)* |
| `JWT_SECRET` | HS256 signing key (≥ 32 bytes) | *(required)* |
| `JWT_EXPIRATION_MS` | JWT lifetime in ms | `86400000` |
| `REDIS_URL` | Redis URL (Upstash `rediss://...` in prod) | `redis://localhost:6379` |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary cloud name | *(required for uploads)* |
| `CLOUDINARY_API_KEY` | Cloudinary API key | *(required for uploads)* |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret | *(required for uploads)* |
| `CLOUDINARY_SIGNED_URL_TTL_SECONDS` | Private delivery signed URL TTL | `300` |
| `RAZORPAY_KEY_ID` | Razorpay Test Mode key ID | `rzp_test_...` |
| `RAZORPAY_KEY_SECRET` | Razorpay Test Mode key secret | *(required for checkout/refunds)* |
| `RAZORPAY_WEBHOOK_SECRET` | Razorpay webhook signing secret | *(required for webhooks)* |
| `CORS_ALLOWED_ORIGINS` | Comma-separated frontend origins | `https://your-app.vercel.app` |
| `WS_ALLOWED_ORIGINS` | Comma-separated WebSocket origins | `https://your-app.vercel.app` |
| `PAYMENT_TEST_MODE` | Keep `false` outside `dev` | `false` |

## Deployment (Render / Railway + Neon + Upstash)

1. **Database (Neon):** Create a Neon PostgreSQL database and copy its JDBC URL (`jdbc:postgresql://<host>/<db>?sslmode=require`), username, and password. Flyway (`V1__init.sql`) runs automatically on startup.
2. **Redis (Upstash):** Create an Upstash Redis database and copy its `rediss://default:<token>@<host>:<port>` URL into `REDIS_URL`.
3. **Backend (Render or Railway):**
   - Connect this repository and select **Docker** (`Dockerfile` is included).
   - Set `SPRING_PROFILES_ACTIVE=prod` and all required environment variables above.
   - Set `CORS_ALLOWED_ORIGINS` and `WS_ALLOWED_ORIGINS` to your deployed frontend URL (no trailing slash).
4. **Razorpay Webhook:** Point Razorpay Test Mode webhooks to `https://<your-backend-host>/api/payments/webhook` using `RAZORPAY_WEBHOOK_SECRET`.
