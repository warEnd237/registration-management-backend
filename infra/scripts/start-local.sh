#!/bin/bash

# Script to start local development environment

set -e

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
INFRA_DIR="$(dirname "$SCRIPT_DIR")"

echo "==================================="
echo "Starting Local Development Environment"
echo "==================================="

# Check if Docker is running
if ! docker info > /dev/null 2>&1; then
    echo "Error: Docker is not running. Please start Docker and try again."
    exit 1
fi

# Create .env.local from .env.example if it doesn't exist
if [ ! -f "$INFRA_DIR/.env.local" ]; then
    echo "Creating .env.local from .env.example..."
    cp "$INFRA_DIR/.env.example" "$INFRA_DIR/.env.local"
    echo "✓ Created .env.local"
else
    echo "✓ Using existing .env.local"
fi

# Start Docker Compose services
echo "Starting Docker services..."
cd "$INFRA_DIR"
docker compose --env-file .env.local up -d

# Wait for PostgreSQL to be ready
echo "Waiting for PostgreSQL to be ready..."
MAX_ATTEMPTS=30
ATTEMPT=0

while [ $ATTEMPT -lt $MAX_ATTEMPTS ]; do
    if docker compose exec -T postgres pg_isready -U reguser -d regdb > /dev/null 2>&1; then
        echo "✓ PostgreSQL is ready!"
        break
    fi
    echo -n "."
    sleep 2
    ATTEMPT=$((ATTEMPT + 1))
done

if [ $ATTEMPT -eq $MAX_ATTEMPTS ]; then
    echo ""
    echo "Error: PostgreSQL failed to start in time."
    exit 1
fi

echo ""
echo "==================================="
echo "✅ Local environment started successfully!"
echo "==================================="
echo ""
echo "Service URLs:"
echo "  PostgreSQL:    postgres://reguser:regpass@localhost:5432/regdb"
echo "  MinIO Console: http://localhost:9001 (user: minioadmin, pass: minioadmin)"
echo "  MinIO S3 API:  http://localhost:9000"
echo "  RabbitMQ:      http://localhost:15672 (user: rmquser, pass: rmqpass)"
echo "  Redis:         redis://localhost:6379"
echo "  OpenSearch:    http://localhost:9200"
echo "  Adminer:       http://localhost:8081"
echo ""
echo "Next steps:"
echo "  1. Backend:  cd ../registration-management-backend && ./scripts/run-backend-dev.sh"
echo "  2. Frontend: cd ../registration-management-frontend && ./scripts/run-frontend-dev.sh"
echo ""
