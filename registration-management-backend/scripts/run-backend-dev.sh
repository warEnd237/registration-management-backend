#!/bin/bash

# Script to run the backend in development mode

set -e

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
BACKEND_DIR="$(dirname "$SCRIPT_DIR")"
PROJECT_ROOT="$(dirname "$BACKEND_DIR")"
INFRA_DIR="$PROJECT_ROOT/infra"

echo "==================================="
echo "Starting Registration Management Backend"
echo "==================================="

# Load environment variables from infra
if [ -f "$INFRA_DIR/.env.local" ]; then
    echo "Loading environment from $INFRA_DIR/.env.local..."
    export $(cat "$INFRA_DIR/.env.local" | grep -v '^#' | xargs)
else
    echo "Warning: $INFRA_DIR/.env.local not found."
    echo "Using default values. Run infra/scripts/start-local.sh first for full setup."
fi

# Set Spring Boot environment variables
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/regdb
export SPRING_DATASOURCE_USERNAME=${POSTGRES_USER:-reguser}
export SPRING_DATASOURCE_PASSWORD=${POSTGRES_PASSWORD:-regpass}
export SPRING_JPA_HIBERNATE_DDL_AUTO=update
export SPRING_JPA_SHOW_SQL=true

# MinIO configuration
export MINIO_ENDPOINT=http://localhost:9000
export MINIO_ACCESS_KEY=${MINIO_ACCESS_KEY:-minioadmin}
export MINIO_SECRET_KEY=${MINIO_SECRET_KEY:-minioadmin}
export MINIO_BUCKET_NAME=registration-docs

# RabbitMQ configuration
export SPRING_RABBITMQ_HOST=localhost
export SPRING_RABBITMQ_PORT=5672
export SPRING_RABBITMQ_USERNAME=${RABBITMQ_DEFAULT_USER:-rmquser}
export SPRING_RABBITMQ_PASSWORD=${RABBITMQ_DEFAULT_PASS:-rmqpass}

# Redis configuration
export SPRING_REDIS_HOST=localhost
export SPRING_REDIS_PORT=6379

# OpenSearch configuration
export OPENSEARCH_HOST=localhost
export OPENSEARCH_PORT=9200

# Server configuration
export SERVER_PORT=8080

echo "Environment configured:"
echo "  Database: PostgreSQL at localhost:5432"
echo "  MinIO: S3 storage at localhost:9000"
echo "  RabbitMQ: Message queue at localhost:5672"
echo "  Redis: Cache at localhost:6379"
echo "  OpenSearch: Search engine at localhost:9200"
echo ""

# Navigate to the actual Spring Boot project directory
cd "$BACKEND_DIR/registration-management-backend"

# Check if Maven wrapper exists
if [ -f "./mvnw" ]; then
    echo "Starting Spring Boot application with Maven..."
    ./mvnw -DskipTests spring-boot:run
elif [ -f "./gradlew" ]; then
    echo "Starting Spring Boot application with Gradle..."
    ./gradlew bootRun
else
    echo "Error: No Maven or Gradle wrapper found."
    exit 1
fi
