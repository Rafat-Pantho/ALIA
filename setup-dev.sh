#!/bin/bash

# ALIA Setup Script for Developers
echo "🚀 Setting up ALIA development environment..."

# Check if config exists
if [ ! -f "alia-config.json" ]; then
    echo "📋 Creating configuration file..."
    cp alia-config.json.example alia-config.json
    echo "⚠️  Please edit alia-config.json and add your API keys"
fi

# Make scripts executable
chmod +x build.sh
chmod +x run-alia.sh

echo "✅ Setup complete!"
echo ""
echo "Next steps:"
echo "1. Edit alia-config.json with your API keys"
echo "2. Run ./build.sh to build the project"
echo "3. Run ./run-alia.sh to start ALIA"
echo ""
echo "Need help? Check README.md or CONTRIBUTING.md"