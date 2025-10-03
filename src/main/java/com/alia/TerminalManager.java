package com.alia;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.concurrent.Task;

import java.io.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Terminal Manager for ALIA
 * Handles system command execution with real-time output
 */
public class TerminalManager {
    private TextArea terminalOutput;
    private Label statusLabel;
    private Process currentProcess;
    private PythonAPIClient apiClient;
    
    public TerminalManager(TextArea terminalOutput, Label statusLabel) {
        this.terminalOutput = terminalOutput;
        this.statusLabel = statusLabel;
        this.apiClient = new PythonAPIClient();
    }
    
    public void executeCommand(String userInput) {
        String command = parseUserCommand(userInput);
        
        Platform.runLater(() -> {
            appendToTerminal("[ALIA] Executing: " + command + "\n");
            statusLabel.setText("Executing command... 🔄");
        });
        
        // Execute command asynchronously
        Task<Void> commandTask = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                executeSystemCommand(command);
                return null;
            }
        };
        
        commandTask.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                statusLabel.setText("Command completed! ✅");
            });
        });
        
        commandTask.setOnFailed(e -> {
            Platform.runLater(() -> {
                Throwable exception = commandTask.getException();
                appendToTerminal("[ERROR] " + exception.getMessage() + "\n");
                statusLabel.setText("Command failed ❌");
            });
        });
        
        new Thread(commandTask).start();
    }
    
    private String parseUserCommand(String userInput) {
        String lower = userInput.toLowerCase();
        
        // System update - use yay for comprehensive updates
        if (lower.contains("update") && (lower.contains("system") || lower.contains("everything"))) {
            return "yay -Syu --noconfirm";
        }
        
        // Find which package is installed - CHECK FIRST before 'install'
        if (lower.contains("find") && (lower.contains("which") || lower.contains("what")) && 
            (lower.contains("installed") || lower.contains("install")) && !lower.contains("remove")) {
            String packageName = extractPackageName(userInput, "find", "which", "what", "installed", "install", "browser", "app", "software", "device", "this");
            if (!packageName.isEmpty()) {
                // Search in both pacman and flatpak
                return String.format(
                    "echo '🔍 Searching for installed packages matching \"%s\"...' && " +
                    "echo '' && echo '📦 Native packages (pacman/yay):' && " +
                    "(pacman -Qs %s 2>/dev/null && pacman -Qi %s 2>/dev/null || echo '  ❌ No native package found') && " +
                    "echo '' && echo '📦 Flatpak packages:' && " +
                    "(flatpak list 2>/dev/null | grep -i %s || echo '  ❌ No flatpak package found') && " +
                    "echo '' && echo '💡 Tip: Use \"search %s\" to find available packages'",
                    packageName, packageName, packageName, packageName, packageName
                );
            }
        }
        
        // Package installation - CHECK AFTER 'find which' with exclusion
        if (lower.contains("install") && !lower.contains("find")) {
            String packageName = extractPackageName(userInput, "install");
            if (!packageName.isEmpty()) {
                // Check if package is in official repos, then use appropriate manager
                // This avoids using || which masks database lock errors
                // Using --noconfirm for yay to avoid interactive prompts hanging the terminal
                return String.format(
                    "if pacman -Si %s &>/dev/null; then " +
                    "sudo pacman -S %s; " +
                    "else " +
                    "yay -S --noconfirm %s; " +
                    "fi",
                    packageName, packageName, packageName
                );
            }
        }
        
        // Package removal - detect which package manager installed it
        if (lower.contains("remove") || lower.contains("uninstall")) {
            String packageName = extractPackageName(userInput, "remove", "uninstall");
            if (!packageName.isEmpty()) {
                // Check if package is installed and which manager owns it
                // pacman -Qi checks if package exists in pacman database
                return String.format("if pacman -Qi %s &>/dev/null; then sudo pacman -Rns %s; else echo 'Package not found or not installed'; fi", packageName, packageName);
            }
        }
        
        // Package search
        if (lower.contains("search")) {
            String packageName = extractPackageName(userInput, "search");
            if (!packageName.isEmpty()) {
                // Search both official repos and AUR
                return String.format("echo '=== Official Repositories ===' && pacman -Ss %s && echo '' && echo '=== AUR Packages ===' && yay -Ss %s", packageName, packageName);
            }
        }
        
        // System information
        if (lower.contains("system") && lower.contains("info")) {
            return "neofetch || (echo 'System Information:' && uname -a && echo && df -h / && echo && free -h)";
        }
        
        // Clean cache
        if (lower.contains("clean") && lower.contains("cache")) {
            return "yay -Sc --noconfirm && paccache -r";
        }
        
        // List packages
        if (lower.contains("list") && lower.contains("package")) {
            return "pacman -Q | wc -l && echo 'packages installed' && echo && echo 'Recently installed:' && pacman -Q --date | tail -10";
        }
        
        // Orphan packages
        if (lower.contains("orphan")) {
            return "pacman -Qtdq && echo 'Remove orphans with: sudo pacman -Rns $(pacman -Qtdq)'";
        }
        
        // Mirror refresh
        if (lower.contains("mirror") && lower.contains("refresh")) {
            return "sudo reflector --latest 20 --protocol https --sort rate --save /etc/pacman.d/mirrorlist";
        }
        
        // Direct command passthrough for advanced users
        if (lower.startsWith("sudo ") || lower.startsWith("pacman ") || 
            lower.startsWith("yay ") || lower.startsWith("systemctl ")) {
            return userInput;
        }
        
        // Default: treat as shell command
        return userInput;
    }
    
    private String extractPackageName(String userInput, String... keywords) {
        String[] words = userInput.split("\\s+");
        
        for (String keyword : keywords) {
            for (int i = 0; i < words.length; i++) {
                if (words[i].toLowerCase().equals(keyword.toLowerCase()) && i + 1 < words.length) {
                    return words[i + 1];
                }
            }
        }
        
        // If no package found after keyword, try to extract any package-like word
        for (String word : words) {
            if (!isKeyword(word) && word.length() > 2 && !word.contains(" ")) {
                return word;
            }
        }
        
        return "";
    }
    
    private boolean isKeyword(String word) {
        String lower = word.toLowerCase();
        return lower.equals("install") || lower.equals("remove") || lower.equals("uninstall") ||
               lower.equals("search") || lower.equals("the") || lower.equals("a") ||
               lower.equals("please") || lower.equals("can") || lower.equals("you") ||
               lower.equals("i") || lower.equals("want") || lower.equals("to") ||
               lower.equals("package") || lower.equals("software") ||
               lower.equals("find") || lower.equals("which") || lower.equals("what") ||
               lower.equals("installed") || lower.equals("browser") || lower.equals("app") ||
               lower.equals("device") || lower.equals("this") || lower.equals("is") ||
               lower.equals("in");
    }
    
    private void executeSystemCommand(String command) throws Exception {
        // Try with retry logic for database lock issues
        final int maxRetries = 3;
        final int retryDelay = 2000; // 2 seconds
        
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            final int currentAttempt = attempt;
            try {
                executeSystemCommandOnce(command, attempt, maxRetries);
                return; // Success, exit retry loop
            } catch (DatabaseLockException e) {
                if (attempt < maxRetries) {
                    Platform.runLater(() -> {
                        appendToTerminal(String.format("\n[ALIA] ⏳ Database locked. Retrying in %d seconds... (Attempt %d/%d)\n", 
                            retryDelay / 1000, currentAttempt + 1, maxRetries));
                    });
                    Thread.sleep(retryDelay);
                } else {
                    Platform.runLater(() -> {
                        appendToTerminal("\n[ALIA] ❌ Failed after " + maxRetries + " attempts.\n");
                        appendToTerminal("💡 Tip: If a package manager is stuck, run: sudo rm /var/lib/pacman/db.lck\n\n");
                    });
                    throw e;
                }
            }
        }
    }
    
    private void executeSystemCommandOnce(String command, int attempt, int maxRetries) throws Exception {
        // Get current user info for proper terminal context
        String user = System.getProperty("user.name");
        String home = System.getProperty("user.home");
        
        // Create an interactive login shell for password prompts and full device access
        // Using bash -l -i ensures interactive mode (password prompts work)
        ProcessBuilder pb = new ProcessBuilder(
            "bash", "-l", "-i", "-c", 
            String.format("cd '%s' && PS1='[%s@$(hostname) $(basename $(pwd))]$ ' && %s", home, user, command)
        );
        
        // DO NOT redirect error stream - keep separate for proper password prompts
        pb.redirectErrorStream(false);
        
        // Inherit ALL environment variables for full system access
        pb.environment().putAll(System.getenv());
        
        // Ensure complete PATH including all system locations
        String currentPath = System.getenv("PATH");
        String fullPath = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin";
        if (currentPath != null && !currentPath.isEmpty()) {
            fullPath = fullPath + ":" + currentPath;
        }
        pb.environment().put("PATH", fullPath);
        
        // Set USER and HOME explicitly
        pb.environment().put("USER", user);
        pb.environment().put("HOME", home);
        pb.environment().put("SHELL", "/bin/bash");
        pb.environment().put("TERM", "xterm-256color");  // Terminal type for proper output
        pb.environment().put("LANG", "en_US.UTF-8");
        
        // Set working directory to user home
        pb.directory(new File(home));
        
        // Show command being executed
        Platform.runLater(() -> {
            appendToTerminal(String.format("[%s@%s %s]$ %s\n", 
                user, getHostname(), new File(home).getName(), command));
        });
        
        currentProcess = pb.start();
        
        // Capture all output for database lock detection
        StringBuilder fullOutput = new StringBuilder();
        boolean databaseLocked = false;
        
        // Read stdout (main output)
        Thread stdoutThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(currentProcess.getInputStream()))) {
                
                String line;
                while ((line = reader.readLine()) != null) {
                    final String outputLine = line;
                    synchronized (fullOutput) {
                        fullOutput.append(outputLine).append("\n");
                    }
                    Platform.runLater(() -> {
                        terminalOutput.appendText(outputLine + "\n");
                        terminalOutput.setScrollTop(Double.MAX_VALUE);
                    });
                    Thread.sleep(5);
                }
            } catch (IOException | InterruptedException e) {
                // Process ended or interrupted
            }
        });
        stdoutThread.setDaemon(true);
        stdoutThread.start();
        
        // Read stderr (errors and password prompts)
        Thread stderrThread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(currentProcess.getErrorStream()))) {
                
                String line;
                while ((line = reader.readLine()) != null) {
                    final String errorLine = line;
                    synchronized (fullOutput) {
                        fullOutput.append(errorLine).append("\n");
                    }
                    Platform.runLater(() -> {
                        // Show errors in red or with error prefix
                        terminalOutput.appendText(errorLine + "\n");
                        terminalOutput.setScrollTop(Double.MAX_VALUE);
                    });
                    Thread.sleep(5);
                }
            } catch (IOException | InterruptedException e) {
                // Process ended or interrupted
            }
        });
        stderrThread.setDaemon(true);
        stderrThread.start();
        
        int exitCode = currentProcess.waitFor();
        
        // Wait for output threads to finish
        stdoutThread.join(1000);
        stderrThread.join(1000);
        
        // Check for database lock error FIRST (before reporting success)
        String output = fullOutput.toString();
        if (output.contains("unable to lock database") || output.contains("could not lock database")) {
            databaseLocked = true;
        }
        
        // If database is locked, throw exception immediately (don't print success)
        if (databaseLocked) {
            throw new DatabaseLockException("Pacman database is locked");
        }
        
        // Only show status if no database lock
        Platform.runLater(() -> {
            if (exitCode == 0) {
                appendToTerminal(String.format("\n[ALIA] ✅ Command completed successfully\n\n"));
            } else if (exitCode == 130) {
                appendToTerminal(String.format("\n[ALIA] ⚠️  Command interrupted\n\n"));
            } else {
                appendToTerminal(String.format("\n[ALIA] ❌ Command failed with exit code: %d\n\n", exitCode));
            }
        });
        
        if (exitCode != 0 && exitCode != 130) { // 130 is Ctrl+C, acceptable
            throw new Exception("Command failed with exit code: " + exitCode);
        }
    }
    
    private String getHostname() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "localhost";
        }
    }
    
    private void appendToTerminal(String text) {
        Platform.runLater(() -> {
            terminalOutput.appendText(text);
            terminalOutput.setScrollTop(Double.MAX_VALUE);
        });
    }
    
    public void clearTerminal() {
        Platform.runLater(() -> {
            terminalOutput.clear();
        });
    }
    
    public void stopCurrentProcess() {
        if (currentProcess != null && currentProcess.isAlive()) {
            currentProcess.destroyForcibly();
            Platform.runLater(() -> {
                appendToTerminal("[ALIA] Process terminated by user\n");
                statusLabel.setText("Process stopped");
            });
        }
    }
    
    public boolean isProcessRunning() {
        return currentProcess != null && currentProcess.isAlive();
    }
    
    public void shutdown() {
        if (currentProcess != null && currentProcess.isAlive()) {
            currentProcess.destroyForcibly();
            try {
                currentProcess.waitFor(3, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    /**
     * Custom exception for database lock errors that should trigger retry logic
     */
    private static class DatabaseLockException extends Exception {
        public DatabaseLockException(String message) {
            super(message);
        }
    }
}