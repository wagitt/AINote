#!/bin/bash
# ========================================
# Local Notes — Linux/macOS 懒启动脚本
# ========================================

JAR_PATH="$HOME/.local-notes/local-notes.jar"
HEALTH_URL="http://localhost:8088/api/health"
LOG_DIR="$HOME/.local-notes/logs"

mkdir -p "$LOG_DIR"

# Check if already running
if curl -s "$HEALTH_URL" > /dev/null 2>&1; then
    echo "[LocalNotes] Service is already running."
    exit 0
fi

# Start service
echo "[LocalNotes] Starting service..."
nohup java -jar "$JAR_PATH" > "$LOG_DIR/service.log" 2>&1 &

# Wait for startup
for i in $(seq 1 15); do
    sleep 1
    if curl -s "$HEALTH_URL" > /dev/null 2>&1; then
        echo "[LocalNotes] Service started successfully!"
        exit 0
    fi
done

echo "[LocalNotes] Warning: Service may still be starting. Proceeding anyway."
exit 0
