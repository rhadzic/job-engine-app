#!/bin/bash
# Start pgAdmin with Podman

echo "🔧 Starting pgAdmin 4..."
echo ""

# Create network if it doesn't exist
podman.exe network create clickup-network 2>/dev/null || echo "Network already exists"

# Remove existing container if it exists
podman.exe rm -f pgadmin 2>/dev/null || true

# Start pgAdmin container in the same network as PostgreSQL
podman.exe run -d \
    --name pgadmin \
    --network clickup-network \
    -e PGADMIN_DEFAULT_EMAIL=admin@admin.com \
    -e PGADMIN_DEFAULT_PASSWORD=admin \
    -p 5050:80 \
    dpage/pgadmin4:latest

if [ $? -eq 0 ]; then
    echo ""
    echo "✅ pgAdmin is running!"
    echo ""
    echo "🌐 Open in browser:"
    echo "   http://localhost:5050"
    echo ""
    echo "📧 Login credentials:"
    echo "   Email: admin@admin.com"
    echo "   Password: admin"
    echo ""
    echo "🔌 To connect to PostgreSQL in pgAdmin:"
    echo "   RIGHT-CLICK on 'Servers' → Register → Server"
    echo ""
    echo "   General tab:"
    echo "     Name: ClickUp Sync DB"
    echo ""
    echo "   Connection tab:"
    echo "     Host: clickup-sync-postgres"
    echo "     Port: 5432"
    echo "     Maintenance database: clickup_sync"
    echo "     Username: postgres"
    echo "     Password: postgres"
    echo ""
    echo "   ⚠️  VAŽNO: Koristi 'clickup-sync-postgres' kao Host (ime kontejnera)!"
    echo ""
    echo "To stop: podman.exe stop pgadmin"
else
    echo ""
    echo "❌ Failed to start pgAdmin"
    exit 1
fi

