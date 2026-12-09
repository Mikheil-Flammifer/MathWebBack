# Mathable backend

Mathable's Spring Boot API serves authentication, math problems, quests, homework, diagnostic exams, video and subscriptions. The [frontend](https://github.com/Mikheil-Flammifer/MathWebFront.git) is deployed separately.

## Local setup

1. Install JDK 21, Maven, and PostgreSQL, or use Docker Compose for the app and database.
2. Copy `.env.example` to `.env`. Set a local database username and password, `APP_BASE_URL=http://localhost:8080`, and `FRONTEND_URL=http://localhost:5173`. Use an SMTP test server for OTP and password-reset flows. Startup requires a nonempty `PADDLE_API_KEY` and an HTTPS `PADDLE_CHECKOUT_URL`. Use Paddle sandbox credentials and URL to exercise checkout.
3. Generate independent values for `JWT_SECRET` (`openssl rand -base64 48`), `MAIL_OUTBOX_ENCRYPTION_KEY` (`openssl rand -base64 32`), and `OTP_PEPPER` (`openssl rand -hex 32`). Keep `.env` out of Git.
4. Run `docker compose up --build`, or start your local PostgreSQL database and run `mvn spring-boot:run`. Flyway applies the schema on startup.
5. Check `http://localhost:8080/actuator/health/readiness`. Run `mvn -B verify` with Docker running for the Testcontainers suite and coverage gate. To run unit tests without Docker, use `mvn -B "-Dtest=*,!*IT,!*IntegrationTest" test`.

## Operations

- [Incident response and recovery](docs/runbook.md)
- [Credential rotation](docs/secret-rotation.md)
- [Deploy and rollback](docs/rollback.md)
- [Redis and object storage rollout](docs/scaling.md)
- [Trusted reverse proxies and rate limiting](docs/rate-limit-proxy.md)
- [Diagnostic exams and seed data](docs/exams.md)

Production uses the `prod` profile with verified PostgreSQL TLS, secure cookies and Flyway validation. Use `/actuator/health/readiness` for deploy checks and `/actuator/health/liveness` for the process health check. Configure secret values in the service's secret manager. The [production Compose file](docker-compose.prod.yml) is the nginx deployment path. Use the [rollback guide](docs/rollback.md) for the Cloudflare Worker and Render path.
