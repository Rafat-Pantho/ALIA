package com.alia;

import javafx.application.Platform;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Simple Interactive Terminal Manager
 * Provides basic terminal functionality that works reliably
 */
public class SimpleTerminalManager {
    private TextArea terminalOutput;
    private TextField terminalInput;
    private String currentDirectory;
    private List<String> commandHistory;
    private int historyIndex;
    
    public SimpleTerminalManager(TextArea terminalOutput, TextField terminalInput) {
        this.terminalOutput = terminalOutput;
        this.terminalInput = terminalInput;
        this.currentDirectory = System.getProperty("user.home");
        this.commandHistory = new ArrayList<>();
        this.historyIndex = -1;
        
        setupTerminalInput();
        showWelcomeMessage();
    }
    
    private void setupTerminalInput() {
        if (terminalInput != null) {
            terminalInput.setOnAction(e -> executeCommand());
            terminalInput.setOnKeyPressed(e -> {
                switch (e.getCode()) {
                    case UP:
                        navigateHistory(-1);
                        e.consume();
                        break;
                    case DOWN:
                        navigateHistory(1);
                        e.consume();
                        break;
                }
            });
        }
    }
    
    private void showWelcomeMessage() {
        Platform.runLater(() -> {
            appendToTerminal("=== ALIA Interactive Terminal ===\n");
            appendToTerminal("Type commands below and press Enter to execute\n");
            appendToTerminal("Current directory: " + currentDirectory + "\n");
            appendToTerminal(getCurrentPrompt());
        });
    }
    
    private void executeCommand() {
        String command = terminalInput.getText().trim();
        if (command.isEmpty()) {
            return;
        }
        
        // Add to history
        if (!commandHistory.isEmpty() && !commandHistory.get(commandHistory.size() - 1).equals(command)) {
            commandHistory.add(command);
        } else if (commandHistory.isEmpty()) {
            commandHistory.add(command);
        }
        historyIndex = commandHistory.size();
        
        // Show command in terminal
        appendToTerminal(command + "\n");
        
        // Clear input
        terminalInput.clear();
        
        // Execute command
        executeSystemCommand(command);
    }
    
    private void executeSystemCommand(String command) {
        if (command.equals("clear")) {
            Platform.runLater(() -> {
                terminalOutput.clear();
                showWelcomeMessage();
            });
            return;
        }
        
        if (command.equals("pwd")) {
            appendToTerminal(currentDirectory + "\n");
            appendToTerminal(getCurrentPrompt());
            return;
        }
        
        if (command.startsWith("cd ")) {
            handleCdCommand(command.substring(3).trim());
            return;
        }
        
        // Show command is executing
        Platform.runLater(() -> appendToTerminal("⚡ Executing: " + command + "...\n"));
        
        // Execute other commands
        new Thread(() -> {
            long startTime = System.currentTimeMillis();
            try {
                ProcessBuilder pb = new ProcessBuilder();
                pb.command("bash", "-c", command);
                pb.directory(new File(currentDirectory));
                
                Process process = pb.start();
                
                // Read output
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String outputLine = line;
                        Platform.runLater(() -> appendToTerminal(outputLine + "\n"));
                    }
                }
                
                // Read error output
                try (BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        final String errorLine = line;
                        Platform.runLater(() -> appendToTerminal("⚠️ " + errorLine + "\n"));
                    }
                }
                
                int exitCode = process.waitFor();
                long duration = System.currentTimeMillis() - startTime;
                Platform.runLater(() -> {
                    if (exitCode == 0) {
                        appendToTerminal("✅ Command completed successfully (" + duration + "ms)\n");
                    } else {
                        appendToTerminal("❌ Command exited with code: " + exitCode + " (" + duration + "ms)\n");
                    }
                    appendToTerminal(getCurrentPrompt());
                });
                
            } catch (Exception e) {
                long duration = System.currentTimeMillis() - startTime;
                Platform.runLater(() -> {
                    appendToTerminal("❌ Error executing command: " + e.getMessage() + " (" + duration + "ms)\n");
                    appendToTerminal(getCurrentPrompt());
                });
            }
        }).start();
    }
    
    private void handleCdCommand(String path) {
        try {
            File newDir;
            if (path.isEmpty() || path.equals("~")) {
                newDir = new File(System.getProperty("user.home"));
            } else if (path.startsWith("/")) {
                newDir = new File(path);
            } else if (path.startsWith("~/")) {
                newDir = new File(System.getProperty("user.home") + path.substring(1));
            } else {
                newDir = new File(currentDirectory, path);
            }
            
            if (newDir.exists() && newDir.isDirectory()) {
                currentDirectory = newDir.getCanonicalPath();
                appendToTerminal("Changed directory to: " + currentDirectory + "\n");
            } else {
                appendToTerminal("cd: " + path + ": No such file or directory\n");
            }
        } catch (IOException e) {
            appendToTerminal("cd: Error: " + e.getMessage() + "\n");
        }
        appendToTerminal(getCurrentPrompt());
    }
    
    private void navigateHistory(int direction) {
        if (commandHistory.isEmpty()) return;
        
        historyIndex += direction;
        if (historyIndex < 0) {
            historyIndex = 0;
        } else if (historyIndex >= commandHistory.size()) {
            historyIndex = commandHistory.size();
            terminalInput.setText("");
            return;
        }
        
        if (historyIndex < commandHistory.size()) {
            terminalInput.setText(commandHistory.get(historyIndex));
            terminalInput.positionCaret(terminalInput.getText().length());
        }
    }
    
    private String getCurrentPrompt() {
        String user = System.getProperty("user.name", "user");
        String hostname = getHostname();
        String shortPath = currentDirectory.replace(System.getProperty("user.home"), "~");
        return String.format("[%s@%s %s]$ ", user, hostname, shortPath);
    }
    
    private String getHostname() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "localhost";
        }
    }
    
    private void appendToTerminal(String text) {
        terminalOutput.appendText(text);
        terminalOutput.setScrollTop(Double.MAX_VALUE);
    }
    
    public void executeCommandFromApp(String command) {
        Platform.runLater(() -> {
            appendToTerminal("[ALIA] Executing: " + command + "\n");
            executeSystemCommand(command);
        });
    }
    
    public void clearTerminal() {
        Platform.runLater(() -> {
            terminalOutput.clear();
            showWelcomeMessage();
        });
    }
    
    public String getCurrentDirectory() {
        return currentDirectory;
    }
    
    public List<String> getCommandHistory() {
        return new ArrayList<>(commandHistory);
    }
}