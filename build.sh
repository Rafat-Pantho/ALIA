#!/bin/bash

# ALIA Build Script - JavaFX + Python Architecture
echo "🔨 Building ALIA - Arch Linux Intelligent Assistant"
echo "=================================================="

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Check dependencies
echo -e "${BLUE}📋 Checking dependencies...${NC}"

# Check Java
if ! command -v java &> /dev/null; then
    echo -e "${RED}❌ Java not found. Please install OpenJDK 11+${NC}"
    exit 1
fi

# Check Python
if ! command -v python3 &> /dev/null; then
    echo -e "${RED}❌ Python3 not found. Please install Python 3.8+${NC}"
    exit 1
fi

# Check JavaFX
if [ ! -d "lib/javafx-sdk-22.0.2" ]; then
    echo -e "${YELLOW}⚠️ JavaFX not found. Setting up...${NC}"
    ./setup-javafx.sh
fi

JAVAFX_PATH="lib/javafx-sdk-22.0.2/lib"

echo -e "${GREEN}✅ Dependencies checked${NC}"

# Setup Python virtual environment
echo -e "${BLUE}🐍 Setting up Python environment...${NC}"
cd python-backend

if [ ! -d "venv" ]; then
    python3 -m venv venv
fi

source venv/bin/activate
pip install --upgrade pip
pip install -r requirements.txt

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✅ Python environment ready${NC}"
else
    echo -e "${RED}❌ Python setup failed${NC}"
    exit 1
fi

cd ..

# Create build directories
echo -e "${BLUE}📁 Creating build directories...${NC}"
mkdir -p build/classes
mkdir -p build/resources

# Copy resources
echo -e "${BLUE}📦 Copying resources...${NC}"
cp -r src/main/resources/* build/resources/

# Compile Java sources
echo -e "${BLUE}☕ Compiling Java sources...${NC}"

# Stage 1: Compile base classes
echo "  📝 Stage 1: Compiling base classes..."
javac -d build/classes \
      --module-path "$JAVAFX_PATH" \
      --add-modules javafx.controls,javafx.fxml \
      src/main/java/com/alia/*.java

if [ $? -ne 0 ]; then
    echo -e "${RED}❌ Base class compilation failed${NC}"
    exit 1
fi

# Stage 2: Compile controllers
echo "  📝 Stage 2: Compiling controllers..."
javac -d build/classes \
      --module-path "$JAVAFX_PATH" \
      --add-modules javafx.controls,javafx.fxml \
      -cp "build/classes" \
      src/main/java/com/alia/controller/*.java

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✅ Java compilation successful${NC}"
else
    echo -e "${RED}❌ Controller compilation failed${NC}"
    exit 1
fi

# Create JAR with manifest
echo -e "${BLUE}📦 Creating JAR file...${NC}"
cd build/classes

# Create manifest
cat > manifest.txt << EOF
Main-Class: com.alia.ALIAApp
Class-Path: ../../${JAVAFX_PATH}/javafx.controls.jar ../../${JAVAFX_PATH}/javafx.base.jar ../../${JAVAFX_PATH}/javafx.graphics.jar ../../${JAVAFX_PATH}/javafx.fxml.jar
EOF

# Create JAR
jar cfm ../../alia.jar manifest.txt com/alia/*.class com/alia/controller/*.class

cd ../..

# Copy resources into JAR
jar uf alia.jar -C build/resources .

if [ -f "alia.jar" ]; then
    echo -e "${GREEN}✅ JAR file created successfully${NC}"
else
    echo -e "${RED}❌ JAR creation failed${NC}"
    exit 1
fi

# Create launcher script
echo -e "${BLUE}🚀 Creating launcher script...${NC}"
cat > run-alia.sh << 'EOF'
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
EOF

chmod +x run-alia.sh

echo ""
echo -e "${GREEN}🎉 Build completed successfully!${NC}"
echo "=================================================="
echo ""
echo -e "${BLUE}📋 What's next:${NC}"
echo "1. Configure API keys (optional): Edit python-backend/alia-config.json"
echo "2. Run ALIA: ./run-alia.sh"
echo ""
echo -e "${YELLOW}💡 Features available:${NC}"
echo "• System updates: 'update my system'"
echo "• Package management: 'install firefox'"
echo "• System information: 'system info'"
echo "• Terminal integration with real-time output"
echo "• Friendly AI assistant (when API key configured)"
echo ""
echo -e "${GREEN}✨ ALIA is ready to help with your Arch Linux system!${NC}"