#!/bin/bash
# Start PostgreSQL with Podman (Git Bash)

echo "🐘 Starting PostgreSQL with Podman..."
echo ""

# Check if podman machine is running
echo "Checking Podman machine status..."
MACHINE_STATUS=$(podman.exe machine list --format "{{.Running}}" 2>/dev/null | head -n 1)

if [ "$MACHINE_STATUS" != "true" ]; then
    echo "⚙️  Podman machine is not running. Starting it..."

    # Check if machine exists
    if ! podman.exe machine list 2>/dev/null | grep -q "podman-machine-default"; then
        echo "🔧 Initializing Podman machine (this may take a few minutes)..."
        podman.exe machine init
    fi

    echo "🚀 Starting Podman machine..."
    podman.exe machine start

    echo "✅ Podman machine started!"
    echo ""
fi

# Create network if it doesn't exist
podman.exe network create clickup-network 2>/dev/null || echo "Network already exists"

# Remove existing container if it exists
podman.exe rm -f clickup-sync-postgres 2>/dev/null || true

# Start PostgreSQL container in network
echo "Starting PostgreSQL container..."
podman.exe run -d \
    --name clickup-sync-postgres \
    --network clickup-network \
    -e POSTGRES_DB=clickup_sync \
    -e POSTGRES_USER=postgres \
    -e POSTGRES_PASSWORD=postgres \
    -p 5432:5432 \
    postgres:16-alpine

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ PostgreSQL is running!"
    echo ""
    echo "Connection details:"
    echo "  From host (Spring Boot): localhost:5432"
    echo "  From pgAdmin: clickup-sync-postgres:5432"
    echo "  Database: clickup_sync"
    echo "  User: postgres"
    echo "  Password: postgres"
else
    echo ""
    echo "❌ Failed to start PostgreSQL"
    exit 1
fi

echo ""
echo "✅ PostgreSQL is running!"
echo ""
echo "Connection details:"
echo "  Host: localhost"
echo "  Port: 5432"
echo "  Database: clickup_sync"
echo "  User: postgres"
echo "  Password: postgres"
echo ""
echo "To stop: podman stop clickup-sync-postgres"

