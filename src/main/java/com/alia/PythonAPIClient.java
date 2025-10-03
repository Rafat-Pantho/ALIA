package com.alia;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Python API Client for ALIA
 * Communicates with Python backend for AI and system operations
 */
public class PythonAPIClient {
    private static final String API_BASE_URL = "http://localhost:8080";
    private Process pythonProcess;
    private boolean backendStarted = false;
    
    public void startBackend() throws Exception {
        if (backendStarted) return;
        
        try {
            // Start Python backend server
            ProcessBuilder pb = new ProcessBuilder(
                "python3", 
                "python-backend/alia_backend.py"
            );
            pb.directory(new File("."));
            pb.redirectErrorStream(true);
            
            pythonProcess = pb.start();
            
            // Wait for backend to start
            Thread.sleep(3000);
            
            // Test connection
            for (int i = 0; i < 10; i++) {
                try {
                    testConnection();
                    backendStarted = true;
                    System.out.println("Python backend started successfully");
                    return;
                } catch (Exception e) {
                    Thread.sleep(1000);
                }
            }
            
            throw new Exception("Backend failed to start after 10 seconds");
            
        } catch (Exception e) {
            System.err.println("Failed to start Python backend: " + e.getMessage());
            throw e;
        }
    }
    
    private void testConnection() throws Exception {
        URL url = new URL(API_BASE_URL + "/health");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(2000);
        
        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            throw new Exception("Backend not ready");
        }
    }
    
    public ChatResponse sendChatMessage(String message) throws Exception {
        String jsonResponse = sendPostRequest("/chat", "{\"message\": \"" + escapeJson(message) + "\"}");
        return parseChatResponse(jsonResponse);
    }
    
    public static class ChatResponse {
        public String response;
        public String retryResponse;
        public java.util.List<CommandResult> commandsExecuted;
        public boolean hadErrors;
        
        public ChatResponse(String response) {
            this.response = response;
            this.retryResponse = null;
            this.commandsExecuted = new java.util.ArrayList<>();
            this.hadErrors = false;
        }
    }
    
    public static class CommandResult {
        public String command;
        public String output;
        public int exitCode;
        public boolean needsInput;
        public String promptMessage;
        
        public CommandResult(String command, String output, int exitCode) {
            this.command = command;
            this.output = output;
            this.exitCode = exitCode;
            this.needsInput = false;
            this.promptMessage = null;
        }
    }
    
    public String executeSystemCommand(String command) throws Exception {
        return sendPostRequest("/system", "{\"command\": \"" + escapeJson(command) + "\"}");
    }
    
    public String sendTerminalInput(String input) throws Exception {
        return sendPostRequest("/terminal/input", "{\"input\": \"" + escapeJson(input) + "\"}");
    }
    
    public String getSystemInfo() throws Exception {
        return sendGetRequest("/system/info");
    }
    
    private String sendPostRequest(String endpoint, String jsonPayload) throws Exception {
        URL url = new URL(API_BASE_URL + endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        
        // Set request properties
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        
        // Send request body
        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }
        
        // Read response
        int responseCode = conn.getResponseCode();
        
        InputStream inputStream = (responseCode >= 200 && responseCode < 300) 
            ? conn.getInputStream() 
            : conn.getErrorStream();
            
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
            
            if (responseCode >= 200 && responseCode < 300) {
                return extractJsonField(response.toString(), "response");
            } else {
                throw new Exception("API Error " + responseCode + ": " + response.toString());
            }
        }
    }
    
    private String sendGetRequest(String endpoint) throws Exception {
        URL url = new URL(API_BASE_URL + endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(10000);
        
        int responseCode = conn.getResponseCode();
        
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
            
            if (responseCode == 200) {
                return extractJsonField(response.toString(), "response");
            } else {
                throw new Exception("API Error " + responseCode);
            }
        }
    }
    
    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
    
    private ChatResponse parseChatResponse(String json) {
        try {
            String response = extractJsonField(json, "response");
            ChatResponse chatResponse = new ChatResponse(response);
            
            // Check if there's a retry response (from error recovery)
            if (json.contains("\"retry_response\"")) {
                String retryResponse = extractJsonField(json, "retry_response");
                chatResponse.retryResponse = retryResponse;
                System.out.println("🔄 Retry response received from error recovery");
            }
            
            // Check if had errors
            if (json.contains("\"had_errors\":true") || json.contains("\"had_errors\": true")) {
                chatResponse.hadErrors = true;
                System.out.println("⚠️ Commands had errors, retry was attempted");
            }
            
            // Check if commands were executed
            if (json.contains("\"commands_executed\"")) {
                int cmdStart = json.indexOf("\"commands_executed\":");
                if (cmdStart != -1) {
                    System.out.println("🔍 Commands were executed by backend");
                }
            }
            
            return chatResponse;
        } catch (Exception e) {
            System.err.println("⚠️ Error parsing chat response: " + e.getMessage());
            return new ChatResponse(json);
        }
    }
    
    private String extractJsonField(String json, String fieldName) {
        try {
            // Simple JSON parsing to extract field
            if (json.contains("\"" + fieldName + "\"")) {
                int start = json.indexOf("\"" + fieldName + "\":");
                if (start == -1) return json;
                
                start = json.indexOf("\"", start + fieldName.length() + 3);
                if (start == -1) return json;
                
                int end = start + 1;
                int escapeCount = 0;
                
                while (end < json.length()) {
                    char c = json.charAt(end);
                    if (c == '\\') {
                        escapeCount++;
                    } else if (c == '"' && escapeCount % 2 == 0) {
                        break;
                    } else {
                        escapeCount = 0;
                    }
                    end++;
                }
                
                if (end < json.length()) {
                    String response = json.substring(start + 1, end);
                    return response.replace("\\n", "\n")
                                  .replace("\\\"", "\"")
                                  .replace("\\\\", "\\")
                                  .replace("\\t", "\t")
                                  .replace("\\r", "\r");
                }
            }
            
            // Fallback: return the whole response
            return json;
            
        } catch (Exception e) {
            System.err.println("JSON parsing error: " + e.getMessage());
            return json;
        }
    }
    
    public void updateSettings(SettingsManager settingsManager) {
        // Update the API client with new settings
        // This method can be used to refresh configuration
        System.out.println("Settings updated for API client");
    }
    
    public void updateApiKey(String apiKey) {
        // Update the API key for the current session
        // The Python backend will read from the settings file
        System.out.println("API key updated");
    }
    
    public void shutdown() {
        if (pythonProcess != null && pythonProcess.isAlive()) {
            pythonProcess.destroyForcibly();
            try {
                pythonProcess.waitFor(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
    
    public boolean isBackendRunning() {
        return backendStarted && pythonProcess != null && pythonProcess.isAlive();
    }
}