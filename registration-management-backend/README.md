# Registration Management Backend

Spring Boot backend service for the Registration Management system.

> **📦 Repository Split Notice:** This is the backend-only repository. The Angular frontend is maintained in a separate repository to allow independent deployment and development workflows.

## Prerequisites

- Java 21 or higher
- Docker and Docker Compose
- Maven (wrapper included)

## Quick Start

### 1. Start Infrastructure Services

First, ensure all required services are running:

```bash
cd ../infra
./scripts/start-local.sh
```

This starts:
- **PostgreSQL** (port 5432) - Database
- **MinIO** (ports 9000/9001) - S3-compatible object storage  
- **RabbitMQ** (ports 5672/15672) - Message broker
- **Redis** (port 6379) - Cache
- **OpenSearch** (port 9200) - Search engine
- **Adminer** (port 8081) - Database viewer

### 2. Run the Backend

```bash
# From the backend directory
./scripts/run-backend-dev.sh
```

Or manually:

```bash
cd registration-management-backend
./mvnw -DskipTests spring-boot:run
```

The backend will start on http://localhost:8080

## Service Access

### Database (PostgreSQL)
- **URL:** `jdbc:postgresql://localhost:5432/regdb`
- **Username:** `reguser`
- **Password:** `regpass`
- **Adminer UI:** http://localhost:8081

### MinIO (S3 Storage)
- **Console:** http://localhost:9001
- **API Endpoint:** http://localhost:9000
- **Access Key:** `minioadmin`
- **Secret Key:** `minioadmin`
- **Default Bucket:** `registration-docs`

### RabbitMQ
- **Management UI:** http://localhost:15672
- **Username:** `rmquser`
- **Password:** `rmqpass`
- **AMQP Port:** 5672

### Redis
- **Connection:** `redis://localhost:6379`

### OpenSearch
- **URL:** http://localhost:9200

## API Endpoints

The backend API is available at:
- Base URL: http://localhost:8080/api

## Seed Demo Data

To populate the database with sample data:

```bash
cd ../infra
./scripts/seed-demo.sh
```

## Environment Configuration

Environment variables are loaded from `../infra/.env.local`. See `.env.example` for available configuration options.

## Development Notes

- The application uses Spring Boot's auto-configuration
- Database schema is auto-created/updated on startup (`spring.jpa.hibernate.ddl-auto=update`)
- Hot reload is enabled in development mode
- All credentials shown are for local development only - never use in production

## Authentication Testing

### Login Credentials (Dev Only)
- **Email:** admin@example.com
- **Password:** admin123

### Testing Login Locally

1. **Start Infrastructure:**
```bash
cd ../infra
docker compose up -d
```

2. **Run Backend:**
```bash
cd registration-management-backend
./mvnw -DskipTests spring-boot:run
```

3. **Test Login Endpoint:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"admin123"}'
```

4. **Run Tests:**
```bash
./mvnw test
```

## Troubleshooting

1. **Port conflicts:** Ensure ports 5432, 6379, 9000, 9001, 9200, 15672 are available
2. **Docker not running:** Start Docker Desktop before running infrastructure scripts
3. **Database connection issues:** Check PostgreSQL container is healthy with `docker ps`
4. **MinIO access:** Verify MinIO is accessible at http://localhost:9001
