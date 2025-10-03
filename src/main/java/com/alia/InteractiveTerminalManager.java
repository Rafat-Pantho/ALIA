package com.alia;

import javafx.application.Platform;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Interactive Terminal Manager for ALIA
 * Provides a fully interactive bash terminal similar to VS Code's integrated terminal
 */
public class InteractiveTerminalManager {
    private TextArea terminalOutput;
    private TextField terminalInput;
    private Process bashProcess;
    private BufferedWriter processInput;
    private BufferedReader processOutput;
    private BufferedReader processError;
    private String currentDirectory;
    private List<String> commandHistory;
    private int historyIndex;
    private BlockingQueue<String> inputQueue;
    private Thread outputReaderThread;
    private Thread errorReaderThread;
    private boolean isRunning;
    
    public InteractiveTerminalManager(TextArea terminalOutput, TextField terminalInput) {
        this.terminalOutput = terminalOutput;
        this.terminalInput = terminalInput;
        this.currentDirectory = System.getProperty("user.home");
        this.commandHistory = new ArrayList<>();
        this.historyIndex = -1;
        this.inputQueue = new LinkedBlockingQueue<>();
        this.isRunning = false;
        
        setupTerminalInput();
        startBashProcess();
    }
    
    private void setupTerminalInput() {
        if (terminalInput != null) {
            terminalInput.setOnKeyPressed(this::handleKeyPressed);
        }
    }
    
    private void handleKeyPressed(KeyEvent event) {
        switch (event.getCode()) {
            case ENTER:
                executeCommand();
                event.consume();
                break;
            case UP:
                navigateHistory(-1);
                event.consume();
                break;
            case DOWN:
                navigateHistory(1);
                event.consume();
                break;
            case TAB:
                // TODO: Implement tab completion
                event.consume();
                break;
        }
    }
    
    private void executeCommand() {
        String command = terminalInput.getText().trim();
        if (command.isEmpty()) {
            return;
        }
        
        // Add to history
        if (!command.equals("") && (commandHistory.isEmpty() || !commandHistory.get(commandHistory.size() - 1).equals(command))) {
            commandHistory.add(command);
        }
        historyIndex = commandHistory.size();
        
        // Clear input
        terminalInput.clear();
        
        // Send command to bash process
        sendCommandToBash(command);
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
    
    private void startBashProcess() {
        try {
            // Start bash process with proper environment
            ProcessBuilder pb = new ProcessBuilder("/bin/bash", "-i");
            pb.environment().put("PS1", "\\[\\033[1;32m\\]\\u@\\h\\[\\033[0m\\]:\\[\\033[1;34m\\]\\w\\[\\033[0m\\]$ ");
            pb.environment().put("TERM", "xterm-256color");
            pb.directory(new File(currentDirectory));
            
            bashProcess = pb.start();
            
            // Get streams
            processInput = new BufferedWriter(new OutputStreamWriter(bashProcess.getOutputStream()));
            processOutput = new BufferedReader(new InputStreamReader(bashProcess.getInputStream()));
            processError = new BufferedReader(new InputStreamReader(bashProcess.getErrorStream()));
            
            isRunning = true;
            
            // Start output readers
            startOutputReaders();
            
            // Show initial prompt
            Platform.runLater(() -> {
                appendToTerminal("ALIA Interactive Terminal Started\n");
                appendToTerminal("Type 'help' for available commands or use any bash command\n");
                appendToTerminal(getCurrentPrompt());
            });
            
        } catch (IOException e) {
            Platform.runLater(() -> {
                appendToTerminal("Failed to start terminal: " + e.getMessage() + "\n");
            });
        }
    }
    
    private void startOutputReaders() {
        // Output reader thread
        outputReaderThread = new Thread(() -> {
            try {
                String line;
                while (isRunning && (line = processOutput.readLine()) != null) {
                    final String outputLine = line;
                    Platform.runLater(() -> {
                        appendToTerminal(outputLine + "\n");
                    });
                }
            } catch (IOException e) {
                if (isRunning) {
                    Platform.runLater(() -> {
                        appendToTerminal("Terminal output error: " + e.getMessage() + "\n");
                    });
                }
            }
        });
        outputReaderThread.setDaemon(true);
        outputReaderThread.start();
        
        // Error reader thread
        errorReaderThread = new Thread(() -> {
            try {
                String line;
                while (isRunning && (line = processError.readLine()) != null) {
                    final String errorLine = line;
                    Platform.runLater(() -> {
                        appendToTerminal("ERROR: " + errorLine + "\n");
                    });
                }
            } catch (IOException e) {
                if (isRunning) {
                    Platform.runLater(() -> {
                        appendToTerminal("Terminal error stream error: " + e.getMessage() + "\n");
                    });
                }
            }
        });
        errorReaderThread.setDaemon(true);
        errorReaderThread.start();
    }
    
    private void sendCommandToBash(String command) {
        try {
            if (processInput != null && isRunning) {
                // Handle special commands
                if (command.equals("clear")) {
                    Platform.runLater(() -> {
                        terminalOutput.clear();
                        appendToTerminal(getCurrentPrompt());
                    });
                    return;
                } else if (command.equals("exit")) {
                    shutdown();
                    return;
                }
                
                // Show command being executed
                Platform.runLater(() -> {
                    appendToTerminal(command + "\n");
                });
                
                // Send to bash
                processInput.write(command + "\n");
                processInput.flush();
                
                // Update current directory if it's a cd command
                if (command.startsWith("cd ")) {
                    updateCurrentDirectory(command.substring(3).trim());
                }
                
            }
        } catch (IOException e) {
            Platform.runLater(() -> {
                appendToTerminal("Failed to execute command: " + e.getMessage() + "\n");
                appendToTerminal(getCurrentPrompt());
            });
        }
    }
    
    private void updateCurrentDirectory(String path) {
        try {
            File newDir;
            if (path.startsWith("/")) {
                newDir = new File(path);
            } else if (path.equals("~") || path.startsWith("~/")) {
                newDir = new File(System.getProperty("user.home") + path.substring(1));
            } else {
                newDir = new File(currentDirectory, path);
            }
            
            if (newDir.exists() && newDir.isDirectory()) {
                currentDirectory = newDir.getCanonicalPath();
            }
        } catch (IOException e) {
            // Directory update failed, keep current directory
        }
    }
    
    private String getCurrentPrompt() {
        String user = System.getProperty("user.name", "user");
        String hostname = getHostname();
        String shortPath = currentDirectory.replace(System.getProperty("user.home"), "~");
        return String.format("%s@%s:%s$ ", user, hostname, shortPath);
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
        // This method allows the app to execute commands programmatically
        Platform.runLater(() -> {
            appendToTerminal("[ALIA] " + command + "\n");
            sendCommandToBash(command);
        });
    }
    
    public void shutdown() {
        isRunning = false;
        
        try {
            if (processInput != null) {
                processInput.close();
            }
            if (bashProcess != null && bashProcess.isAlive()) {
                bashProcess.destroyForcibly();
            }
        } catch (IOException e) {
            // Ignore errors during shutdown
        }
        
        Platform.runLater(() -> {
            appendToTerminal("\nTerminal session ended.\n");
        });
    }
    
    public boolean isRunning() {
        return isRunning && bashProcess != null && bashProcess.isAlive();
    }
    
    public String getCurrentDirectory() {
        return currentDirectory;
    }
    
    public List<String> getCommandHistory() {
        return new ArrayList<>(commandHistory);
    }
}