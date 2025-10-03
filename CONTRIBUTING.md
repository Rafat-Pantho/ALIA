# Contributing to ALIA

Thank you for your interest in contributing to ALIA (Arch Linux Intelligent Assistant)! This project needs help from experienced developers to reach its full potential.

## 🚨 Current Status

**This project is in early development and has many issues that need fixing.** We welcome contributions of all kinds!

## 🎯 Priority Areas

### High Priority Issues
- **Chat Auto-Scroll**: Sometimes doesn't scroll to the bottom properly
- **Terminal Execution**: Command execution stability needs improvement
- **Theme Consistency**: Theme switching has UI inconsistencies
- **Error Handling**: Better error messages and graceful failure handling
- **Performance**: Memory usage and execution speed optimizations

### Medium Priority
- **Code Documentation**: Adding comments and improving code clarity
- **Unit Testing**: Creating comprehensive test suites
- **UI/UX Polish**: Improving the user interface and experience
- **Feature Completion**: Finishing partially implemented features

### Low Priority
- **New Features**: Adding additional functionality
- **Internationalization**: Multi-language support
- **Advanced Theming**: Custom theme creation

## 🛠️ Development Setup

### Prerequisites
- Java 11+ (OpenJDK recommended)
- Python 3.8+
- JavaFX 22+
- Git

### Local Development
1. Fork the repository
2. Clone your fork locally
3. Set up the development environment:
   ```bash
   # Copy configuration template
   cp alia-config.json.example alia-config.json
   # Add your API keys to alia-config.json
   
   # Build the project
   chmod +x build.sh
   ./build.sh
   
   # Run for testing
   ./run-alia.sh
   ```

## 📝 Code Guidelines

### Java Code
- Follow standard Java naming conventions
- Use meaningful variable and method names
- Add JavaDoc comments for public methods
- Keep methods focused and concise
- Handle exceptions appropriately

### Python Code
- Follow PEP 8 style guidelines
- Use type hints where possible
- Write descriptive docstrings
- Handle errors gracefully
- Use meaningful variable names

### Commit Messages
Use clear, descriptive commit messages:
```
feat: add terminal command history navigation
fix: resolve chat auto-scroll issue
docs: update README installation instructions
refactor: improve error handling in AI backend
```

## 🐛 Reporting Issues

When reporting bugs, please include:
- **Operating System**: Arch Linux version
- **Java Version**: Output of `java -version`
- **Python Version**: Output of `python --version`
- **Steps to Reproduce**: Clear steps to trigger the issue
- **Expected Behavior**: What should happen
- **Actual Behavior**: What actually happens
- **Screenshots**: If applicable
- **Console Output**: Any error messages or logs

## 🔧 Submitting Pull Requests

### Before You Start
1. Check existing issues to avoid duplicating work
2. Create an issue to discuss major changes
3. Fork the repository and create a feature branch

### Pull Request Process
1. **Create a feature branch**: `git checkout -b feature/your-feature-name`
2. **Make your changes**: Focus on one issue per PR
3. **Test thoroughly**: Ensure your changes don't break existing functionality
4. **Update documentation**: If your changes affect usage
5. **Commit your changes**: Use clear commit messages
6. **Push to your fork**: `git push origin feature/your-feature-name`
7. **Create a Pull Request**: Include a clear description of changes

### Pull Request Requirements
- [ ] Code follows project conventions
- [ ] Changes are tested and working
- [ ] Documentation is updated if needed
- [ ] Commit messages are clear and descriptive
- [ ] No merge conflicts with main branch

## 🧪 Testing

### Manual Testing
Before submitting a PR, please test:
- [ ] Application starts successfully
- [ ] Chat interface works correctly
- [ ] Terminal commands execute properly
- [ ] Theme switching functions
- [ ] No console errors during normal operation

### Automated Testing
We're working on setting up automated testing. Contributions to test infrastructure are highly appreciated!

## 📚 Resources

### Learning JavaFX
- [Official JavaFX Documentation](https://openjfx.io/)
- [JavaFX FXML Tutorial](https://docs.oracle.com/javafx/2/fxml_get_started/jfxpub-fxml_get_started.htm)

### Learning the Codebase
- Start with `src/main/java/com/alia/ALIAApp.java` (main entry point)
- Review `src/main/java/com/alia/controller/MainViewController.java` (UI controller)
- Check `python-backend/alia_backend.py` (AI backend)

## ❓ Getting Help

### Communication Channels
- **GitHub Issues**: For bug reports and feature requests
- **GitHub Discussions**: For questions and general discussion
- **Pull Request Comments**: For code-specific questions

### Mentorship
If you're new to JavaFX or the project, don't hesitate to ask for help! Experienced contributors are happy to provide guidance.

## 🏆 Recognition

Contributors will be:
- Listed in the project README
- Credited in release notes
- Invited to join the project team (for regular contributors)

## 📄 Code of Conduct

Please be respectful and professional in all interactions. We want this to be a welcoming environment for developers of all skill levels.

---

Thank you for helping make ALIA better! Every contribution, no matter how small, is appreciated. 🙏