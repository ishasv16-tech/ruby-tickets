# Concert Ticket Reservation System (Jennie Ruby, BTS, BLACKPINK)

Full-stack seat booking app with three artists: **Jennie** (80 seats per show), **BLACKPINK** (a 25-seat room) and **BTS** (stadiums with 50,000 seats each).

Stack: **React (Vite) → Spring Boot 3 (Java 17) → MySQL 8**, packaged with Docker Compose, tested at three levels, and deployed to a cloud VM through GitHub Actions.

> Student project. Show dates, venues and prices are sample data.

## Project structure

```
jennie-ruby-tickets/
├── docker-compose.yml          # db, backend, frontend + test services
├── .env.example                # copy to .env and set passwords
├── .github/workflows/deploy.yml# CI: run all tests → CD: deploy over SSH
├── database/init.sql           # schema, trigger, view, demo data
├── api-tests/                  # Postman collection (run by Newman)
├── backend/                    # Spring Boot REST API + JUnit tests
│   ├── Dockerfile              # deps → test → build → runtime stages
│   └── src/main/java/com/jennieruby/tickets/
│       ├── model/              # Concert, Seat, Booking (JPA entities)
│       ├── repository/         # Spring Data JPA (+ row-lock query, view query)
│       ├── service/            # BookingService (transactions, business rules)
│       ├── controller/         # REST endpoints
│       ├── dto/                # request/response records with validation
│       └── exception/          # ApiException + global error handler
└── frontend/                   # React app served by nginx
    ├── Dockerfile              # deps → test → build → nginx stages
    ├── nginx.conf              # serves the app, proxies /api to backend
    └── src/                    # App, components, api.js, utils.js (+ tests)
```

## Run everything with Docker

```bash
cp .env.example .env          # then edit the passwords
docker compose up -d --build
```

Open **http://localhost**. First start takes a minute while MySQL loads `init.sql`.

## Run the tests

```bash
docker compose --profile test run --rm backend-tests    # JUnit 5 + Mockito + MockMvc
docker compose --profile test run --rm frontend-tests   # Vitest
docker compose --profile test run --rm api-tests        # Newman: 18 requests against the live API + DB
```

The API tests also check the database trigger: available seats drop by 2 after a booking and come back after cancelling.

## Run in VS Code without Docker (development)

Recommended extensions: *Extension Pack for Java*, *Spring Boot Extension Pack*, *Docker*.

1. **Database** – in MySQL 8: `mysql -u root -p < database/init.sql`
2. **Backend** – needs Maven installed:
   ```powershell
   cd backend
   $env:DB_USER="root"; $env:DB_PASSWORD="your_mysql_password"
   mvn spring-boot:run          # http://localhost:8080
   mvn test                     # unit tests
   ```
3. **Frontend**:
   ```bash
   cd frontend
   npm install
   npm run dev                  # http://localhost:5173 (proxies /api to :8080)
   npm test
   ```

## How 50,000 seats work

A stadium can't send 50,000 seats to the browser, so BTS shows are split into **100 blocks of 500 seats** (floor F1–F10, lower bowl L1–L30, upper bowl U1–U60). The app loads the block summary first, shows a block map, and fetches the seats of one block only when you open it. Your selection (up to 4 seats) stays while you move between blocks. Small venues (Jennie, BLACKPINK) have a single block, so you go straight to the seats.

Seeding BTS creates 100,000 seat rows on the first start, so the first `docker compose up` takes a little longer.

## REST API

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/concerts` | All shows with seats left |
| GET | `/api/concerts/{id}` | One show |
| GET | `/api/concerts/{id}/blocks` | Block summary (seats left per block) |
| GET | `/api/concerts/{id}/seats` | Seat map. Shows over 500 seats need `?block=NAME` |
| POST | `/api/bookings` | Book 1–4 seats → `201` with reference |
| GET | `/api/bookings/{reference}` | One booking |
| GET | `/api/bookings?email=` | Bookings for an email |
| DELETE | `/api/bookings/{reference}` | Cancel and release seats |
| GET | `/api/stats` | Sold seats and revenue per show (DB view) |
| GET | `/actuator/health` | Health check used by Docker |

Errors return `{status, error, message, timestamp}` with `400`, `404` or `409`.

## Deploy to the cloud (AWS EC2)

1. **Push** this folder to a GitHub repo (branch `main`).
2. **Launch an EC2 instance**: Ubuntu 24.04, at least 2 GB RAM (t3.small). Security group: allow port **22** (your IP) and **80** (anywhere).
   On a 1 GB free-tier instance, add swap first:
   `sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile`
3. **Install Docker and start the app** on the server:
   ```bash
   curl -fsSL https://get.docker.com | sh
   sudo usermod -aG docker ubuntu && newgrp docker
   git clone https://github.com/<you>/jennie-ruby-tickets.git && cd jennie-ruby-tickets
   cp .env.example .env && nano .env
   docker compose up -d --build
   ```
   Visit `http://<EC2-public-IP>`.
4. **Automatic deploys (CI/CD)** – in GitHub → Settings → Secrets → Actions add:
   `SERVER_HOST` (public IP), `SERVER_USER` (`ubuntu`), `SERVER_SSH_KEY` (contents of your `.pem`).
   Every push to `main` now runs all three test suites, and deploys only if they pass.

The same steps work on Azure VM, Google Compute Engine or DigitalOcean: any Linux VM with Docker.

If you change the DB passwords after the first start, run `docker compose down -v` once, because MySQL only applies them to an empty volume.

## Concepts used

| Area | Where |
|---|---|
| Normalisation (3NF), PK/FK, UNIQUE, CHECK | `init.sql` tables |
| Trigger | `trg_seat_availability` keeps `available_seats` correct |
| View | `v_concert_sales` → `/api/stats` |
| Recursive CTE + joins | generates 80, 25 and 50,000 seats per show |
| Composite unique index | `(concert_id, block_name, row_label, seat_number)` also serves the block lookup |
| ACID transaction + row locking | `@Transactional` + `SELECT … FOR UPDATE` stops double booking |
| OOP | encapsulated entities with behaviour (`bookFor`, `release`, `cancel`), enums, records |
| Layered architecture | controller → service → repository |
| Validation & exception handling | Bean Validation, `@RestControllerAdvice` |
| Unit testing | JUnit 5, Mockito, MockMvc, Vitest |
| API testing | Postman collection run by Newman |
| Containers | multi-stage Dockerfiles, Compose profiles, health checks |
| CI/CD & cloud | GitHub Actions → EC2 over SSH |
