#!/bin/bash

# Script to seed demo data

set -e

SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"
INFRA_DIR="$(dirname "$SCRIPT_DIR")"

echo "==================================="
echo "Seeding Demo Data"
echo "==================================="

# Load environment variables
if [ -f "$INFRA_DIR/.env.local" ]; then
    export $(cat "$INFRA_DIR/.env.local" | grep -v '^#' | xargs)
else
    echo "Error: .env.local not found. Run start-local.sh first."
    exit 1
fi

# Seed PostgreSQL with demo data
echo "Seeding PostgreSQL database..."
cat <<EOF | docker compose -f "$INFRA_DIR/docker-compose.yml" exec -T postgres psql -U reguser -d regdb
-- Create demo tables if they don't exist
CREATE TABLE IF NOT EXISTS registrations (
    id SERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    registration_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert demo data
INSERT INTO registrations (name, email) VALUES 
    ('John Doe', 'john.doe@example.com'),
    ('Jane Smith', 'jane.smith@example.com'),
    ('Bob Johnson', 'bob.johnson@example.com')
ON CONFLICT (email) DO NOTHING;

SELECT COUNT(*) as total_registrations FROM registrations;
EOF

echo "✓ PostgreSQL seeded with demo data"

# Setup MinIO bucket and upload sample file
echo "Setting up MinIO bucket..."

# Check if mc (MinIO Client) is available
if command -v mc &> /dev/null; then
    echo "Using local mc client..."
    MC_CMD="mc"
else
    echo "Using dockerized mc client..."
    MC_CMD="docker run --rm --network host -v ${INFRA_DIR}:/data --entrypoint mc minio/mc"
fi

# Configure MinIO client
$MC_CMD alias set local-minio http://localhost:9000 minioadmin minioadmin --api s3v4

# Create bucket if it doesn't exist
$MC_CMD mb local-minio/registration-docs --ignore-existing

# Create a sample placeholder file
echo "Sample document for registration system" > /tmp/sample-doc.txt
$MC_CMD cp /tmp/sample-doc.txt local-minio/registration-docs/sample-doc.txt
rm /tmp/sample-doc.txt

echo "✓ MinIO bucket 'registration-docs' created with sample file"

# Alternative Docker-based approach (commented out)
: '
# If mc is not installed locally, you can use this Docker-based approach:
docker run --rm --network host \
    -e MC_HOST_minio=http://minioadmin:minioadmin@localhost:9000 \
    minio/mc mb minio/registration-docs --ignore-existing

docker run --rm --network host \
    -e MC_HOST_minio=http://minioadmin:minioadmin@localhost:9000 \
    minio/mc sh -c "echo Sample document > /tmp/sample.txt && mc cp /tmp/sample.txt minio/registration-docs/"
'

echo ""
echo "==================================="
echo "✅ Demo data seeded successfully!"
echo "==================================="
echo ""
echo "Note: To use MinIO client (mc) locally, install it from:"
echo "  https://min.io/docs/minio/linux/reference/minio-mc.html"
echo ""
