#!/usr/bin/env python3
"""
ALIA Backend Server
Handles AI chat, system commands, and terminal integration
"""

import json
import subprocess
import sys
import os
import threading
import time
import select
import pty
import fcntl
import termios
import struct
from http.server import HTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse
import shlex

# Add current directory to path
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

# AI Dependencies (optional)
try:
    import google.generativeai as genai
    GEMINI_AVAILABLE = True
except ImportError:
    GEMINI_AVAILABLE = False

try:
    import openai
    OPENAI_AVAILABLE = True
except ImportError:
    OPENAI_AVAILABLE = False

class ALIAConfig:
    """Configuration manager for ALIA"""
    
    def __init__(self):
        self.config = self.load_config()
    
    def load_config(self):
        """Load configuration from file or create defaults"""
        config_file = os.path.join('..', 'alia-config.json')
        
        try:
            with open(config_file, 'r') as f:
                return json.load(f)
        except FileNotFoundError:
            # Default configuration
            default_config = {
                'ai_provider': 'gemini',
                'api_key': '',
                'personality': 'friendly_waifu',
                'terminal_timeout': 30,
                'max_output_lines': 1000
            }
            self.save_config(default_config)
            return default_config
    
    def save_config(self, config):
        """Save configuration to file"""
        config_file = os.path.join('..', 'alia-config.json')
        with open(config_file, 'w') as f:
            json.dump(config, f, indent=2)
    
    def get(self, key, default=None):
        return self.config.get(key, default)

class ALIAPersonality:
    """ALIA's personality and response system"""
    
    FRIENDLY_RESPONSES = [
        "I'm here to help you with your Arch system! 💙",
        "Let me take care of that for you~ ✨",
        "Sure thing! I love helping you with Linux tasks! 😊",
        "Of course! I'm always happy to assist you! 💕",
        "I'll help you with that right away! 🚀",
        "Let's make your system even more awesome together! 💙"
    ]
    
    ERROR_RESPONSES = [
        "Oops! Something went wrong, but don't worry, I'm still here! 😅",
        "Hmm, that didn't work as expected... Let me try a different approach! 💭",
        "Sorry about that! Even I make mistakes sometimes~ 😔",
        "That's strange... Let me think of another way to help you! 🤔"
    ]
    
    SUCCESS_RESPONSES = [
        "Perfect! Everything worked beautifully! ✨",
        "Success! I'm so happy it worked! 😊",
        "Yay! Task completed successfully! 💙",
        "Great! Your system is now updated and happy! 🎉"
    ]
    
    @staticmethod
    def get_friendly_response():
        import random
        return random.choice(ALIAPersonality.FRIENDLY_RESPONSES)
    
    @staticmethod
    def get_error_response():
        import random
        return random.choice(ALIAPersonality.ERROR_RESPONSES)
    
    @staticmethod
    def get_success_response():
        import random
        return random.choice(ALIAPersonality.SUCCESS_RESPONSES)

class AIProvider:
    """AI chat provider interface"""
    
    def __init__(self, config):
        self.config = config
        self.provider = config.get('ai_provider', 'gemini')
        # Prefer provider-specific keys if available
        self.api_key = ''
        if self.provider == 'gemini':
            self.api_key = config.get('gemini_api_key', '') or config.get('api_key', '')
            self.model_name = config.get('gemini_model', 'gemini-2.0-flash-exp')
        elif self.provider == 'openai':
            self.api_key = config.get('openai_api_key', '') or config.get('api_key', '')
            self.model_name = config.get('openai_model', 'gpt-3.5-turbo')
        else:
            self.api_key = config.get('api_key', '')
            self.model_name = 'gemini-2.0-flash-exp'
        self.model = None
        
        if self.api_key:
            self.setup_provider()
    
    def setup_provider(self):
        """Initialize the AI provider"""
        try:
            if self.provider == 'gemini' and GEMINI_AVAILABLE:
                genai.configure(api_key=self.api_key)
                self.model = genai.GenerativeModel(self.model_name)
                print("✅ Gemini AI initialized")
            elif self.provider == 'openai' and OPENAI_AVAILABLE:
                openai.api_key = self.api_key
                self.model = self.model_name
                print("✅ OpenAI initialized")
            else:
                print("⚠️ No AI provider configured")
        except Exception as e:
            print(f"❌ AI setup error: {e}")
            self.model = None
    
    def generate_response(self, message, context=""):
        """Generate AI response with ALIA personality - optimized for speed"""
        if not self.model:
            return self.get_local_response(message)
        
        try:
            system_prompt = (
                "You are ALIA, a friendly and helpful Arch Linux assistant. "
                "You have a warm, caring personality like a devoted companion who loves helping with Linux tasks. "
                "Keep responses short (2-3 sentences max), friendly, and technical when needed. "
                "Use emojis occasionally. Show enthusiasm for Linux and system administration. "
                "CRITICAL RULES FOR COMMANDS:\n"
                "1. Always wrap shell commands in ```bash or ``` code blocks (never inline backticks)\n"
                "2. For folder structures with files, use MULTIPLE commands separated by && or newlines:\n"
                "   - First: mkdir -p for folders\n"
                "   - Second: touch for creating empty files\n"
                "   Example: mkdir -p ~/Desktop/project/src && touch ~/Desktop/project/src/main.py\n"
                "3. For file structure creation, interpret tree-like formats correctly:\n"
                "   ssd/|-hh/|-jj/|-py.py means: mkdir -p ~/Desktop/ssd/hh ~/Desktop/ssd/jj && touch ~/Desktop/ssd/jj/py.py ~/Desktop/ssd/ud.py\n"
                "4. For deleting: use 'rm -rf folder' or 'rm file'\n"
                "5. For moving: use 'mv source destination'\n"
                "6. For copying: use 'cp -r source destination'\n"
                "7. For package installation: use 'sudo pacman -S package-name' or 'yay -S package-name'\n"
                "Commands in code blocks will execute automatically. BE CONCISE."
            )
            
            full_prompt = f"{system_prompt}\n\nUser: {message}"
            if context:
                full_prompt += f"\nSystem context: {context}"
            
            if self.provider == 'gemini':
                # Configure generation with faster parameters and safety settings
                generation_config = {
                    'temperature': 0.7,  # Lower temperature for faster, more focused responses
                    'top_p': 0.8,
                    'top_k': 40,
                    'max_output_tokens': 300,  # Increased for longer commands
                }
                
                # Safety settings to allow legitimate system administration commands
                safety_settings = [
                    {"category": "HARM_CATEGORY_HARASSMENT", "threshold": "BLOCK_NONE"},
                    {"category": "HARM_CATEGORY_HATE_SPEECH", "threshold": "BLOCK_NONE"},
                    {"category": "HARM_CATEGORY_SEXUALLY_EXPLICIT", "threshold": "BLOCK_NONE"},
                    {"category": "HARM_CATEGORY_DANGEROUS_CONTENT", "threshold": "BLOCK_MEDIUM_AND_ABOVE"}
                ]
                
                response = self.model.generate_content(
                    full_prompt,
                    generation_config=generation_config,
                    safety_settings=safety_settings
                )
                
                # Check if content was blocked by safety filters
                if hasattr(response, 'candidates') and response.candidates:
                    if hasattr(response.candidates[0], 'finish_reason'):
                        if response.candidates[0].finish_reason == 2:  # SAFETY
                            print("Content blocked by safety filters, using fallback")
                            fallback = self.generate_fallback_command(message)
                            if fallback and fallback != "I'm here to help with your Arch Linux system! What would you like to do? 💙":
                                return fallback
                            return self.get_local_response(message)
                
                return response.text
            elif self.provider == 'openai':
                response = openai.ChatCompletion.create(
                    model=self.model,
                    messages=[
                        {"role": "system", "content": system_prompt},
                        {"role": "user", "content": message}
                    ],
                    max_tokens=150,  # Shorter for faster responses
                    temperature=0.7
                )
                return response.choices[0].message.content
        except Exception as e:
            print(f"AI error: {e}")
            # Try fallback command generation first, then local response
            fallback = self.generate_fallback_command(message)
            if fallback and fallback != "I'm here to help with your Arch Linux system! What would you like to do? 💙":
                return fallback
            return self.get_local_response(message)
    
    def get_local_response(self, message):
        """Local responses when AI is not available"""
        lower = message.lower()
        
        if any(word in lower for word in ['hello', 'hi', 'hey']):
            return "Hi there! I'm ALIA, your Arch Linux assistant! How can I help you today? 💙"
        
        if 'how are you' in lower:
            return "I'm doing great! Ready to help you with your Arch system! ✨"
        
        if any(word in lower for word in ['thank', 'thanks']):
            return "You're so welcome! I love helping you! 😊💙"
        
        if any(word in lower for word in ['update', 'upgrade']):
            return "I'll help you update your system! Using yay for the best experience~ 🚀"
        
        if 'install' in lower:
            return "I'll find and install the best package for you! Let me handle that~ ✨"
        
        return "I'm here to help with your Arch Linux system! What would you like to do? 💙"
    
    def generate_fallback_command(self, message):
        """Generate commands when AI fails or is unavailable"""
        lower = message.lower()
        
        # File structure creation
        if any(phrase in lower for phrase in ['create', 'make']) and any(word in lower for word in ['folder', 'directory', 'structure', 'file']):
            if 'ssd' in lower and ('hh' in lower or 'jj' in lower):
                return '''I'll create that file structure for you! 📁

```bash
mkdir -p ~/Desktop/ssd/hh ~/Desktop/ssd/jj ~/Desktop/ssd/llm
touch ~/Desktop/ssd/jj/py.py ~/Desktop/ssd/llm/jk.py ~/Desktop/ssd/ud.py
```

File structure created successfully! ✨'''
            
            # Generic file structure
            return '''I'll help you create that structure! 📁

```bash
mkdir -p ~/Desktop/project
touch ~/Desktop/project/README.md
```

Let me know what specific folders and files you need! 💙'''
        
        # Package installation
        if 'install' in lower:
            packages = []
            common_packages = ['firefox', 'chrome', 'git', 'vim', 'nano', 'htop', 'neofetch', 'discord', 'code', 'nodejs', 'python']
            for pkg in common_packages:
                if pkg in lower:
                    packages.append(pkg)
            
            if packages:
                pkg_list = ' '.join(packages)
                return f'''I'll install {pkg_list} for you! 📦

```bash
sudo pacman -S {pkg_list}
```

Installing packages now! ✨'''
            else:
                return '''I can help you install packages! What would you like to install? 📦

Examples:
```bash
sudo pacman -S firefox
yay -S discord
```'''
        
        # System update
        if any(word in lower for word in ['update', 'upgrade']):
            return '''I'll update your system! 🚀

```bash
sudo pacman -Syu
```

Updating all packages to the latest versions! ✨'''
        
        # Directory listing
        if any(phrase in lower for phrase in ['list', 'show', 'ls']) and any(word in lower for word in ['file', 'directory', 'folder']):
            return '''Here are your files! 📂

```bash
ls -la
```

Showing all files and directories! ✨'''
        
        # System info
        if any(phrase in lower for phrase in ['system info', 'system information', 'neofetch', 'specs']):
            return '''Here's your system information! 💻

```bash
neofetch
```

Showing system specs! ✨'''
        
        return None

class InteractiveTerminal:
    """Interactive terminal session with PTY support for sudo and password prompts"""
    
    def __init__(self):
        self.master_fd = None
        self.slave_fd = None
        self.process = None
        self.current_directory = os.path.expanduser('~')
        self.output_buffer = []
        self.waiting_for_input = False
        self.start_session()
    
    def start_session(self):
        """Start a persistent bash session with PTY"""
        try:
            # Create pseudo-terminal
            self.master_fd, self.slave_fd = pty.openpty()
            
            # Set terminal size
            winsize = struct.pack('HHHH', 24, 80, 0, 0)
            fcntl.ioctl(self.slave_fd, termios.TIOCSWINSZ, winsize)
            
            # Start bash in the PTY
            self.process = subprocess.Popen(
                ['/bin/bash', '--norc', '-i'],
                stdin=self.slave_fd,
                stdout=self.slave_fd,
                stderr=self.slave_fd,
                close_fds=True,
                cwd=self.current_directory,
                env=os.environ.copy()
            )
            
            # Make master fd non-blocking
            flags = fcntl.fcntl(self.master_fd, fcntl.F_GETFL)
            fcntl.fcntl(self.master_fd, fcntl.F_SETFL, flags | os.O_NONBLOCK)
            
            # Clear initial bash output
            time.sleep(0.1)
            self._read_available_output()
            
            print("✅ Interactive terminal session started")
        except Exception as e:
            print(f"❌ Failed to start terminal session: {e}")
    
    def _read_available_output(self, timeout=0.5):
        """Read all available output from terminal"""
        output = []
        end_time = time.time() + timeout
        
        while time.time() < end_time:
            try:
                ready, _, _ = select.select([self.master_fd], [], [], 0.1)
                if ready:
                    data = os.read(self.master_fd, 4096).decode('utf-8', errors='replace')
                    if data:
                        output.append(data)
                else:
                    # No more data available
                    if output:  # If we've read something, wait a bit more
                        time.sleep(0.1)
                    else:
                        break
            except (OSError, IOError):
                break
        
        return ''.join(output)
    
    def execute_command(self, command):
        """Execute command in interactive terminal"""
        if not self.process or self.process.poll() is not None:
            self.start_session()
        
        try:
            # Send command
            os.write(self.master_fd, (command + '\n').encode('utf-8'))
            
            # Read output with longer timeout for commands
            time.sleep(0.2)  # Give command time to start
            output = self._read_available_output(timeout=2.0)
            
            # Check if waiting for password/input
            if any(prompt in output.lower() for prompt in ['password', '[sudo]', 'passphrase']):
                self.waiting_for_input = True
                return {
                    'output': output,
                    'needs_input': True,
                    'exit_code': None
                }
            
            self.waiting_for_input = False
            return {
                'output': output,
                'needs_input': False,
                'exit_code': 0  # PTY doesn't easily provide exit codes
            }
            
        except Exception as e:
            return {
                'output': f"Terminal error: {str(e)}",
                'needs_input': False,
                'exit_code': -1
            }
    
    def send_input(self, text):
        """Send input (like password) to terminal"""
        try:
            os.write(self.master_fd, (text + '\n').encode('utf-8'))
            time.sleep(0.2)
            output = self._read_available_output(timeout=1.0)
            self.waiting_for_input = False
            return {
                'output': output,
                'needs_input': False,
                'exit_code': 0
            }
        except Exception as e:
            return {
                'output': f"Input error: {str(e)}",
                'needs_input': False,
                'exit_code': -1
            }
    
    def get_bash_prompt(self):
        """Get current bash prompt"""
        try:
            username = os.environ.get('USER', 'user')
            hostname = subprocess.check_output(['hostname'], text=True).strip()
            dir_name = os.path.basename(self.current_directory) if self.current_directory != os.path.expanduser('~') else '~'
            return f"[{username}@{hostname} {dir_name}]$ "
        except:
            return "$ "
    
    def close(self):
        """Close terminal session"""
        try:
            if self.process:
                self.process.terminate()
                self.process.wait(timeout=2)
            if self.master_fd:
                os.close(self.master_fd)
            if self.slave_fd:
                os.close(self.slave_fd)
        except:
            pass

class SystemManager:
    """System command execution and management"""
    
    def __init__(self, config):
        self.config = config
        self.timeout = config.get('terminal_timeout', 30)
        self.max_lines = config.get('max_output_lines', 1000)
        self.current_directory = os.path.expanduser('~')  # Track current directory
        self.interactive_terminal = InteractiveTerminal()  # NEW: Interactive terminal
    
    def get_bash_prompt(self):
        """Get bash-style prompt with user@hostname and current directory"""
        try:
            username = os.environ.get('USER', 'user')
            hostname = subprocess.check_output(['hostname'], text=True).strip()
            
            # Get current directory name (not full path)
            cwd = self.current_directory
            home = os.path.expanduser('~')
            
            # Replace home with ~ for display
            if cwd.startswith(home):
                display_dir = '~' + cwd[len(home):]
            else:
                display_dir = cwd
            
            # Get just the last directory name for cleaner display
            dir_name = os.path.basename(cwd) if cwd != home else '~'
            
            return f"[{username}@{hostname} {dir_name}]$ "
        except Exception as e:
            return "$ "
    
    def update_directory(self, command):
        """Update current directory based on cd commands"""
        try:
            # Check if command is a cd command
            if command.strip().startswith('cd '):
                target = command.strip()[3:].strip()
                
                # Handle special cases
                if not target or target == '~':
                    self.current_directory = os.path.expanduser('~')
                elif target == '-':
                    # cd - not supported in subprocess, keep current
                    pass
                else:
                    # Expand user and make absolute path
                    target_path = os.path.expanduser(target)
                    if not os.path.isabs(target_path):
                        target_path = os.path.join(self.current_directory, target_path)
                    
                    # Normalize path (resolve .. and .)
                    target_path = os.path.normpath(target_path)
                    
                    # Check if directory exists
                    if os.path.isdir(target_path):
                        self.current_directory = target_path
        except Exception as e:
            # If anything goes wrong, keep current directory
            pass
    
    def execute_command(self, user_input):
        """Execute system command with proper parsing and safety"""
        try:
            command = self.parse_user_command(user_input)
            
            if command.startswith("BLOCKED:"):
                return {"status": "blocked", "output": command}
            
            print(f"🔧 Executing: {command}")
            
            # Execute with timeout and real-time output
            result = self.run_command_with_output(command)
            
            return {
                "status": "success" if result["exit_code"] == 0 else "error",
                "output": result["output"],
                "exit_code": result["exit_code"]
            }
            
        except Exception as e:
            return {
                "status": "error",
                "output": f"Execution error: {str(e)}",
                "exit_code": -1
            }
    
    def parse_user_command(self, user_input):
        """Parse natural language to system commands"""
        lower = user_input.lower().strip()
        
        # Safety blocks for dangerous operations
        dangerous_patterns = [
            'rm -rf /', 'mkfs', 'fdisk', 'parted', 'dd if=',
            'format', 'grub-install', 'bootloader', 'partition'
        ]
        
        for pattern in dangerous_patterns:
            if pattern in lower:
                return f"BLOCKED: Dangerous operation '{pattern}' blocked for safety"
        
        # File/folder structure creation
        if any(phrase in lower for phrase in ['make folder', 'create folder', 'create directory', 'make directory', 'folder structure']):
            # This is a complex operation, let AI handle it with proper guidance
            # Return empty to let AI process with enhanced prompt
            return ""
        
        # File/folder deletion - check for file/folder context before package removal
        # This must come BEFORE package removal to avoid false matches
        if any(word in lower for word in ['delete', 'remove']) and \
           any(target in lower for target in ['folder', 'file', 'directory', 'project', 'from desktop', 'from documents']):
            # This is likely a file/folder operation, let AI handle it
            return ""
        
        # File/folder moving/renaming
        if any(phrase in lower for phrase in ['move folder', 'move file', 'rename folder', 'rename file', 'change location']):
            # Let AI handle to construct proper mv command
            return ""
        
        # System update - use yay for comprehensive updates
        if any(phrase in lower for phrase in ['update system', 'upgrade system', 'system update']):
            return "yay -Syu --noconfirm"
        
        # Find which package is installed (e.g., "find which chromium browser is installed")
        # CHECK THIS FIRST before 'install' to avoid false matches on "installed"
        if 'find' in lower and ('which' in lower or 'what' in lower) and ('installed' in lower or 'install' in lower):
            if 'remove' not in lower:  # Handle find-only, not find-and-remove
                package = self.extract_package_name(user_input, 'find', 'which', 'what', 'installed', 'install', 'browser', 'app', 'software', 'device', 'this')
                if package:
                    # Search for installed packages in pacman/yay AND flatpak
                    return f"echo '🔍 Searching for installed packages matching \"{package}\"...' && " \
                           f"echo '' && echo '📦 Native packages (pacman/yay):' && " \
                           f"(pacman -Qs {package} 2>/dev/null && pacman -Qi {package} 2>/dev/null || echo '  ❌ No native package found') && " \
                           f"echo '' && echo '📦 Flatpak packages:' && " \
                           f"(flatpak list 2>/dev/null | grep -i {package} || echo '  ❌ No flatpak package found' ) && " \
                           f"echo '' && echo '💡 Tip: Use \"search {package}\" to find available packages'"
                return "echo 'Please specify which package to find'"
        
        # Package installation - intelligent package selection
        # This comes AFTER 'find which' to avoid conflicting with "find which X is installed"
        if 'install' in lower and 'find' not in lower:
            package = self.extract_package_name(user_input, 'install')
            if package:
                # Check if package is in official repos, then use appropriate manager
                # Using if/else instead of || to avoid masking database lock errors
                # Using --noconfirm for yay to avoid interactive prompts
                return f"if pacman -Si {package} &>/dev/null; then sudo pacman -S {package}; else yay -S --noconfirm {package}; fi"
            return "echo 'Please specify a package to install'"
        
        # Find and remove pattern (e.g., "find which X is installed and remove it")
        if 'find' in lower and 'remove' in lower:
            # Extract package name from various patterns
            package = self.extract_package_name(user_input, 'find', 'which', 'remove', 'uninstall', 'delete')
            if package:
                # First search for the package, then check if installed, then offer removal
                return f"echo '🔍 Searching for \"{package}\"...' && " \
                       f"if pacman -Qs {package} &>/dev/null; then " \
                       f"echo '✅ Found installed package(s):' && pacman -Qs {package} && " \
                       f"echo '' && echo '🗑️  Removing...' && " \
                       f"sudo pacman -Rns {package}; " \
                       f"else " \
                       f"echo '❌ Package \"{package}\" is not installed on your system.' && " \
                       f"echo '💡 You can search for similar packages with: pacman -Ss {package}'; " \
                       f"fi"
            return "echo 'Please specify which package to find and remove'"
        
        # Package removal - check which package manager owns it
        # Only match if NOT a file/folder operation (already handled above)
        if any(word in lower for word in ['remove', 'uninstall', 'delete']) and \
           not any(target in lower for target in ['folder', 'file', 'directory', 'project', 'from desktop', 'from documents']):
            package = self.extract_package_name(user_input, 'remove', 'uninstall', 'delete')
            if package:
                # Check if package is installed and remove with appropriate manager
                # pacman -Qi works for both official and AUR packages (yay installs to pacman db)
                return f"if pacman -Qi {package} &>/dev/null; then sudo pacman -Rns {package}; else echo '❌ Package \"{package}\" is not installed. Use \"search {package}\" to find available packages.'; fi"
            return "echo 'Please specify a package to remove'"
        
        # Package search
        if 'search' in lower:
            package = self.extract_package_name(user_input, 'search')
            if package:
                # Search both official repos and AUR
                return f"echo '=== Official Repositories ===' && pacman -Ss {package} && echo '' && echo '=== AUR Packages ===' && yay -Ss {package}"
            return "pacman -Ss && yay -Ss"
        
        # System information
        if any(phrase in lower for phrase in ['system info', 'system information', 'neofetch']):
            return "neofetch || (echo 'System Information:' && uname -a && echo && df -h / && echo && free -h)"
        
        # Clean cache
        if 'clean' in lower and ('cache' in lower or 'clean system' in lower):
            return "yay -Sc --noconfirm && paccache -r"
        
        # List packages
        if 'list package' in lower or 'show package' in lower:
            return "echo 'Installed packages:' && pacman -Q | wc -l && echo && echo 'Recent installations:' && expac --timefmt='%Y-%m-%d %T' '%l\\t%n' | sort | tail -10"
        
        # Orphan packages
        if 'orphan' in lower:
            return "echo 'Orphaned packages:' && pacman -Qtdq || echo 'No orphaned packages found'"
        
        # Mirror refresh
        if 'mirror' in lower and ('refresh' in lower or 'update' in lower):
            return "sudo reflector --latest 20 --protocol https --sort rate --save /etc/pacman.d/mirrorlist"
        
        # Service management
        if 'service' in lower or 'systemctl' in lower:
            if 'status' in lower:
                service = self.extract_service_name(user_input)
                if service:
                    return f"systemctl status {service}"
                return "systemctl --type=service --state=active"
        
        # Direct command execution for power users
        if any(lower.startswith(cmd) for cmd in ['sudo ', 'pacman ', 'yay ', 'systemctl ', 'journalctl ']):
            return user_input
        
        # Safe utility commands
        safe_commands = ['ls', 'pwd', 'whoami', 'date', 'uptime', 'df', 'free', 'ps', 'top', 'htop']
        if any(lower.startswith(cmd) for cmd in safe_commands):
            return user_input
        
        return f"echo 'Command interpretation: {user_input}' && {user_input}"
    
    def extract_package_name(self, text, *keywords):
        """Extract package name from user input with improved pattern matching"""
        words = text.split()
        
        # Skip words that are definitely not package names
        skip_words = {
            'the', 'and', 'or', 'install', 'remove', 'uninstall', 'delete',
            'package', 'packages', 'please', 'can', 'you', 'find', 'which',
            'is', 'are', 'installed', 'program', 'programs', 'application',
            'app', 'it', 'them', 'my', 'in', 'on', 'from', 'to', 'for'
        }
        
        # Look for package name after keywords
        for keyword in keywords:
            for i, word in enumerate(words):
                if word.lower() == keyword.lower() and i + 1 < len(words):
                    candidate = words[i + 1].lower()
                    if candidate not in skip_words:
                        return words[i + 1]
        
        # Fallback: find potential package name (longest word that's not a skip word)
        potential_packages = []
        for word in words:
            if len(word) > 2 and word.lower() not in skip_words:
                potential_packages.append(word)
        
        # Return the longest word as it's likely the package name
        if potential_packages:
            return max(potential_packages, key=len)
        
        return ""
    
    def extract_service_name(self, text):
        """Extract service name from user input"""
        words = text.split()
        for word in words:
            if word.endswith('.service') or (len(word) > 3 and word not in ['status', 'service', 'systemctl']):
                return word
        return ""
    
    def run_command_with_output(self, command):
        """Run command using interactive terminal for proper sudo/password support"""
        try:
            # Use interactive terminal for better sudo support
            result = self.interactive_terminal.execute_command(command)
            
            # Format output with bash prompt
            prompt = self.interactive_terminal.get_bash_prompt()
            formatted_output = f"{prompt}{command}\n{result['output']}"
            
            # Update our tracked directory
            self.update_directory(command)
            self.interactive_terminal.current_directory = self.current_directory
            
            return {
                "output": formatted_output,
                "exit_code": result.get('exit_code', 0),
                "needs_input": result.get('needs_input', False)
            }
            
        except Exception as e:
            return {
                "output": f"Command execution error: {str(e)}",
                "exit_code": -1
            }

class ALIAHandler(BaseHTTPRequestHandler):
    """HTTP request handler for ALIA API"""
    
    def __init__(self, *args, config=None, ai_provider=None, system_manager=None, **kwargs):
        self.config = config
        self.ai_provider = ai_provider
        self.system_manager = system_manager
        super().__init__(*args, **kwargs)
    
    def extract_bash_commands(self, response):
        """Extract bash commands from AI response text"""
        import re
        
        commands = []
        
        # Pattern 1: Code blocks with bash: ```bash\ncommand\n```
        bash_pattern = r'```bash\s*\n(.*?)```'
        bash_matches = re.findall(bash_pattern, response, re.DOTALL)
        commands.extend([cmd.strip() for cmd in bash_matches if cmd.strip()])
        
        # Pattern 2: Generic code blocks: ```\ncommand\n```
        generic_pattern = r'```\s*\n(.*?)```'
        generic_matches = re.findall(generic_pattern, response, re.DOTALL)
        for match in generic_matches:
            cmd = match.strip()
            # Only add if it looks like a shell command and not already added
            if cmd and cmd not in commands and self.is_valid_shell_command(cmd):
                commands.append(cmd)
        
        # Pattern 3: Inline backticks: `command`
        inline_pattern = r'`([^`]+)`'
        inline_matches = re.findall(inline_pattern, response)
        for match in inline_matches:
            cmd = match.strip()
            # Only add if it's a valid shell command and not already added
            if cmd and cmd not in commands and self.is_valid_shell_command(cmd) and ' ' in cmd:
                commands.append(cmd)
        
        return commands
    
    def is_valid_shell_command(self, command):
        """Check if the command starts with a valid shell command"""
        valid_commands = [
            'mkdir', 'rmdir', 'touch', 'rm', 'cp', 'mv', 'ln',
            'sudo', 'pacman', 'yay', 'systemctl', 'cd', 'ls', 'cat',
            'chmod', 'chown', 'find', 'grep', 'sed', 'awk',
            'echo', 'tar', 'unzip', 'wget', 'curl', 'git',
            'if', 'for', 'while'  # Shell constructs
        ]
        
        cmd_lower = command.lower().strip()
        first_word = cmd_lower.split()[0] if cmd_lower.split() else ''
        
        return any(first_word == valid_cmd or first_word.startswith(valid_cmd + ' ') 
                   for valid_cmd in valid_commands)
    
    def has_error_indicators(self, output):
        """Check if command output contains error indicators"""
        if not output:
            return False
        
        error_keywords = [
            'error:', 'failed', 'cannot', 'permission denied', 
            'not found', 'no such file', 'invalid', 'fatal:',
            'command not found', 'does not exist', 'unable to'
        ]
        
        output_lower = output.lower()
        return any(keyword in output_lower for keyword in error_keywords)
    
    def format_error_context(self, error_details, original_message):
        """Format error context for AI to understand and fix"""
        context = f"The user asked: '{original_message}'\n\n"
        context += "I executed commands but got errors:\n\n"
        
        for error in error_details:
            context += f"Command: {error['command']}\n"
            context += f"Exit code: {error['exit_code']}\n"
            context += f"Output:\n{error['output']}\n\n"
        
        context += "Please provide a fix command in a code block to resolve this error. "
        context += "Analyze the error and provide the corrected command or alternative approach."
        
        return context
    
    def do_GET(self):
        """Handle GET requests"""
        parsed_path = urlparse(self.path)
        
        if parsed_path.path == '/health':
            self.send_json_response({'status': 'healthy', 'message': 'ALIA backend is running! 💙'})
        elif parsed_path.path == '/system/info':
            self.handle_system_info()
        else:
            self.send_error_response(404, "Endpoint not found")
    
    def do_POST(self):
        """Handle POST requests"""
        try:
            # Read request body
            content_length = int(self.headers.get('Content-Length', 0))
            post_data = self.rfile.read(content_length)
            
            # Parse JSON
            try:
                data = json.loads(post_data.decode('utf-8'))
            except json.JSONDecodeError:
                self.send_error_response(400, "Invalid JSON")
                return
            
            # Route requests
            parsed_path = urlparse(self.path)
            
            if parsed_path.path == '/chat':
                self.handle_chat(data)
            elif parsed_path.path == '/system':
                self.handle_system_command(data)
            elif parsed_path.path == '/terminal/input':
                self.handle_terminal_input(data)
            else:
                self.send_error_response(404, "Endpoint not found")
                
        except Exception as e:
            self.send_error_response(500, f"Server error: {str(e)}")
    
    def handle_chat(self, data):
        """Handle chat messages - now with automatic command extraction, execution, and error recovery"""
        message = data.get('message', '').strip()
        if not message:
            self.send_error_response(400, "No message provided")
            return
        
        try:
            # Generate AI response
            response = self.ai_provider.generate_response(message)
            
            # Extract bash commands from AI response
            commands = self.extract_bash_commands(response)
            
            if commands:
                # Execute extracted commands
                print(f"🔧 Extracted {len(commands)} command(s) from AI response")
                command_results = []
                has_errors = False
                error_details = []
                
                for cmd in commands:
                    print(f"📋 Executing: {cmd}")
                    result = self.system_manager.run_command_with_output(cmd)
                    
                    cmd_result = {
                        'command': cmd,
                        'output': result['output'],
                        'exit_code': result['exit_code']
                    }
                    
                    # Check if command needs input (password prompt)
                    if result.get('needs_input', False):
                        cmd_result['needs_input'] = True
                        cmd_result['prompt_message'] = "🔐 Password required. Please enter your password:"
                    
                    command_results.append(cmd_result)
                    
                    # Don't check for errors if waiting for input
                    if not result.get('needs_input', False):
                        # Check for errors (non-zero exit code or error keywords in output)
                        if result['exit_code'] != 0 or self.has_error_indicators(result['output']):
                            has_errors = True
                            error_details.append({
                                'command': cmd,
                                'output': result['output'],
                                'exit_code': result['exit_code']
                            })
                
                # If there were errors, ask AI to fix them
                if has_errors:
                    print(f"⚠️ Command(s) failed, asking AI for fix...")
                    error_context = self.format_error_context(error_details, message)
                    retry_response = self.ai_provider.generate_response(error_context)
                    
                    # Extract and execute fix commands
                    fix_commands = self.extract_bash_commands(retry_response)
                    if fix_commands:
                        print(f"🔧 Executing {len(fix_commands)} fix command(s)...")
                        for fix_cmd in fix_commands:
                            print(f"📋 Fix: {fix_cmd}")
                            fix_result = self.system_manager.run_command_with_output(fix_cmd)
                            command_results.append({
                                'command': fix_cmd,
                                'output': fix_result['output'],
                                'exit_code': fix_result['exit_code']
                            })
                    
                    # Return both original response and retry response
                    self.send_json_response({
                        'response': response,
                        'retry_response': retry_response,
                        'commands_executed': command_results,
                        'had_errors': True
                    })
                else:
                    # Success - return normal response
                    self.send_json_response({
                        'response': response,
                        'commands_executed': command_results,
                        'had_errors': False
                    })
            else:
                # No commands found, return response only
                self.send_json_response({'response': response})
                
        except Exception as e:
            error_response = ALIAPersonality.get_error_response()
            self.send_json_response({'response': f"{error_response}\nError: {str(e)}"})
    
    def handle_terminal_input(self, data):
        """Handle password/input for interactive terminal"""
        input_text = data.get('input', '').strip()
        if input_text is None:  # Allow empty passwords
            self.send_error_response(400, "No input provided")
            return
        
        try:
            result = self.system_manager.interactive_terminal.send_input(input_text)
            self.send_json_response({
                'output': result['output'],
                'needs_input': result['needs_input'],
                'exit_code': result.get('exit_code', 0)
            })
        except Exception as e:
            self.send_json_response({
                'output': f"Input error: {str(e)}",
                'needs_input': False,
                'exit_code': -1
            })
    
    def handle_system_command(self, data):
        """Handle system command execution"""
        command = data.get('command', '').strip()
        if not command:
            self.send_error_response(400, "No command provided")
            return
        
        try:
            result = self.system_manager.execute_command(command)
            self.send_json_response({
                'response': result['output'],
                'status': result['status'],
                'exit_code': result.get('exit_code', 0)
            })
        except Exception as e:
            self.send_json_response({
                'response': f"Command execution failed: {str(e)}",
                'status': 'error',
                'exit_code': -1
            })
    
    def handle_system_info(self):
        """Handle system information request"""
        try:
            result = self.system_manager.execute_command("system info")
            self.send_json_response({'response': result['output']})
        except Exception as e:
            self.send_error_response(500, f"Failed to get system info: {str(e)}")
    
    def send_json_response(self, data, status_code=200):
        """Send JSON response"""
        response = json.dumps(data, ensure_ascii=False).encode('utf-8')
        
        self.send_response(status_code)
        self.send_header('Content-Type', 'application/json; charset=utf-8')
        self.send_header('Content-Length', str(len(response)))
        self.send_header('Access-Control-Allow-Origin', '*')
        self.send_header('Access-Control-Allow-Methods', 'GET, POST, OPTIONS')
        self.send_header('Access-Control-Allow-Headers', 'Content-Type')
        self.end_headers()
        
        self.wfile.write(response)
    
    def send_error_response(self, status_code, message):
        """Send error response"""
        self.send_json_response({'error': message}, status_code)
    
    def log_message(self, format, *args):
        """Custom logging"""
        timestamp = time.strftime('%H:%M:%S')
        print(f"[{timestamp}] {format % args}")

def create_handler(config, ai_provider, system_manager):
    """Create request handler with dependencies"""
    def handler(*args, **kwargs):
        return ALIAHandler(*args, config=config, ai_provider=ai_provider, 
                          system_manager=system_manager, **kwargs)
    return handler

def main():
    """Main application entry point"""
    print("🚀 Starting ALIA Backend Server...")
    print("=" * 50)
    
    # Initialize configuration
    config = ALIAConfig()
    print(f"📋 Configuration loaded")
    
    # Initialize AI provider
    ai_provider = AIProvider(config)
    print(f"🤖 AI Provider: {config.get('ai_provider', 'local')}")
    
    # Initialize system manager
    system_manager = SystemManager(config)
    print(f"🔧 System manager initialized")
    
    # Create HTTP server
    server_address = ('localhost', 8080)
    handler_class = create_handler(config, ai_provider, system_manager)
    
    try:
        httpd = HTTPServer(server_address, handler_class)
        print(f"🌐 Server running on http://localhost:8080")
        print(f"💙 ALIA is ready to help!")
        print("=" * 50)
        
        httpd.serve_forever()
        
    except KeyboardInterrupt:
        print("\n🛑 Shutting down ALIA backend...")
        httpd.shutdown()
        print("👋 Goodbye!")
    except Exception as e:
        print(f"❌ Server error: {e}")
        sys.exit(1)

if __name__ == '__main__':
    main()