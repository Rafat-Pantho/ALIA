# ALIA - Arch Linux Intelligent Assistant

<div align="center">
  <img src="src/main/resources/app logo 2.jpeg" alt="ALIA Logo" width="120" height="120">
  
  **A JavaFX-based AI assistant designed specifically for Arch Linux systems**
  
  [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
  [![Java](https://img.shields.io/badge/Java-11+-orange.svg)](https://www.oracle.com/java/)
  [![JavaFX](https://img.shields.io/badge/JavaFX-22+-blue.svg)](https://openjfx.io/)
  [![Python](https://img.shields.io/badge/Python-3.8+-green.svg)](https://www.python.org/)
</div>

## ⚠️ Development Status

**This application is currently in active development and is NOT production-ready.**

The app is not properly finished. There are a lot of bugs to be fixed and not all features are properly implemented. Any help from experienced developers is greatly appreciated for this open source project. **Please contribute to the project!**

### Known Issues:
- Chat scrolling may not always reach the bottom
- Terminal command execution needs improvements
- Theme switching has some UI inconsistencies
- Error handling needs enhancement
- Performance optimizations required
- Documentation is incomplete

## 🎯 Purpose

ALIA (Arch Linux Intelligent Assistant) exists to make working with Arch Linux faster, clearer, and more approachable—especially for newcomers—while still being powerful for experienced users. Core purposes of this project:

1. Project Scaffolding Assistance: Help users design and generate sensible project folder structures or starter templates (e.g., Python script layout, Java module skeleton, small app prototypes).
2. Package Installation & Setup: Simplify installing, updating, removing, and configuring packages from Arch repositories (and eventually AUR helpers) with safe, human‑readable explanations before execution.
3. Arch Knowledge Querying: Let users ask natural language questions about Arch Linux concepts, official repos, common packages, usage patterns, and receive concise, trustworthy guidance.
4. System & Config Assistance (Non‑Bootloader): Help inspect and adjust non‑bootloader configuration files (e.g., pacman.conf, locale, mirrors, service units) with preview diffs before applying changes.
5. Workflow Simplification: Reduce repetitive terminal friction by combining chat + command + context so routine Arch usage (maintenance, diagnostics, exploration) becomes easier and more discoverable.
6. Beginner Onboarding: Provide friendly, contextual explanations, step-by-step instructions, and guardrails so new Arch users can learn while doing instead of copy‑pasting blindly.

Planned expansions of the Purpose scope include: safe AUR integration, profile-based environment provisioning (gaming / dev / media), and guided recovery helpers.

## 🚀 Features

- **AI-Powered Assistant**: Integration with Google Gemini and OpenAI APIs
- **Interactive Terminal**: Built-in terminal with command execution
- **System Management**: Arch Linux package management and system updates
- **Dual Themes**: Dark and light mode support
- **Chat Interface**: Conversational AI interaction
- **Real-time Command Output**: Live terminal feedback

## 🛠️ Technologies Used

- **Frontend**: JavaFX 22+ with FXML
- **Backend**: Python 3.8+ with Flask
- **AI Integration**: Google Gemini API, OpenAI API
- **Build System**: Bash scripts with modular compilation
- **Architecture**: Client-server model with REST API communication

## 📋 Prerequisites

### System Requirements
- **Arch Linux** (primary target)
- **Java 11+** (OpenJDK recommended)
- **Python 3.8+**
- **Git** (for cloning)

### Dependencies
```bash
# Install Java
sudo pacman -S jdk-openjdk

# Install Python and pip
sudo pacman -S python python-pip

# Install Git
sudo pacman -S git
```

## 🔧 Installation

### 1. Clone the Repository
```bash
git clone https://github.com/yourusername/alia-arch-assistant.git
cd alia-arch-assistant
```

### 2. Set Up Configuration
```bash
# Copy the example configuration
cp alia-config.json.example alia-config.json

# Edit with your API keys
nano alia-config.json
```

### 3. Configure API Keys
Edit `alia-config.json` and add your API keys:
```json
{
  "ai_provider": "gemini",
  "gemini_api_key": "YOUR_GEMINI_API_KEY_HERE",
  "openai_api_key": "YOUR_OPENAI_API_KEY_HERE"
}
```

### 4. Build the Application
```bash
chmod +x build.sh
./build.sh
```

### 5. Run ALIA
```bash
./run-alia.sh
```

## 🔑 API Key Setup

### Google Gemini API
1. Visit [Google AI Studio](https://makersuite.google.com/app/apikey)
2. Create a new API key
3. Add it to `alia-config.json` as `gemini_api_key`

### OpenAI API (Optional)
1. Visit [OpenAI API Keys](https://platform.openai.com/api-keys)
2. Create a new API key
3. Add it to `alia-config.json` as `openai_api_key`

## 🏗️ Project Structure

```
alia-arch-assistant/
├── src/main/java/          # Java source code
│   ├── com/alia/           # Main application classes
│   └── resources/          # FXML, CSS, and images
├── python-backend/         # Python Flask backend
├── build.sh               # Build script
├── run-alia.sh            # Launch script
├── alia-config.json.example  # Configuration template
└── README.md              # This file
```

## 🤝 Contributing

We welcome contributions! This project needs help with:

### Priority Areas:
- **Bug Fixes**: Resolving existing issues
- **UI/UX Improvements**: Better interface design
- **Performance Optimization**: Code efficiency improvements
- **Feature Implementation**: Completing partial features
- **Documentation**: Code comments and user guides
- **Testing**: Unit tests and integration tests

### How to Contribute:
1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Development Guidelines:
- Follow Java code conventions
- Use meaningful commit messages
- Test your changes thoroughly
- Update documentation as needed

## 🐛 Known Issues & Roadmap

### Current Issues:
- [ ] Chat auto-scroll reliability
- [ ] Terminal command execution stability
- [ ] Theme switching consistency
- [ ] Error handling improvements
- [ ] Memory usage optimization

### Planned Features:
- [ ] Plugin system
- [ ] Advanced system monitoring
- [ ] Custom themes
- [ ] Voice interaction
- [ ] Multi-language support

## 📝 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- **Arch Linux Community** for inspiration
- **OpenJFX Team** for JavaFX framework
- **Google** for Gemini API
- **OpenAI** for GPT API
- **Contributors** who help improve this project

## 📞 Support

- **Issues**: [GitHub Issues](https://github.com/yourusername/alia-arch-assistant/issues)
- **Discussions**: [GitHub Discussions](https://github.com/yourusername/alia-arch-assistant/discussions)
- **Wiki**: [Project Wiki](https://github.com/yourusername/alia-arch-assistant/wiki)

---

<div align="center">
  <b>Help make ALIA better! Star ⭐ the repo and contribute to the project!</b>
</div>