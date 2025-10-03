#!/bin/bash

# ALIA Launcher Script
echo "🚀 Starting ALIA - Arch Linux Intelligent Assistant"

# Check if built
if [ ! -f "alia.jar" ]; then
    echo "❌ ALIA not built. Run ./build.sh first"
    exit 1
fi

# Start Python backend
echo "🐍 Starting Python backend..."
cd python-backend
source venv/bin/activate
python3 alia_backend.py &
PYTHON_PID=$!
cd ..

# Wait for backend to start
sleep 3

# Start JavaFX application
echo "☕ Starting JavaFX UI..."
java --module-path lib/javafx-sdk-22.0.2/lib \
     --add-modules javafx.controls,javafx.fxml \
     -jar alia.jar

# Cleanup
echo "🧹 Cleaning up..."
kill $PYTHON_PID 2>/dev/null
echo "👋 ALIA shutdown complete"
