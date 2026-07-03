#!/bin/bash
# ========================================
# Local Notes — 停止服务脚本
# ========================================

PID_FILE="$HOME/.local-notes/local-notes.pid"

if [ -f "$PID_FILE" ]; then
    PID=$(cat "$PID_FILE")
    if kill -0 "$PID" 2>/dev/null; then
        echo "[LocalNotes] Stopping service (PID: $PID)..."
        kill "$PID"
        sleep 2
        if kill -0 "$PID" 2>/dev/null; then
            echo "[LocalNotes] Force killing..."
            kill -9 "$PID"
        fi
        echo "[LocalNotes] Service stopped."
    else
        echo "[LocalNotes] Service is not running (stale PID)."
    fi
    rm -f "$PID_FILE"
else
    echo "[LocalNotes] No PID file found. Service may not be running."
fi
