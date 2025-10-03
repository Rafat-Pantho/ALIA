package com.alia;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Manages ALIA settings and API keys stored locally on the device
 */
public class SettingsManager {
    
    private static final String CONFIG_DIR = System.getProperty("user.home") + "/.config/alia";
    private static final String SETTINGS_FILE = CONFIG_DIR + "/settings.properties";
    private static final String API_KEYS_FILE = CONFIG_DIR + "/api_keys.properties";
    
    private Properties settings;
    private Properties apiKeys;
    
    // Backend config file (used by Python backend)
    private static final String BACKEND_CONFIG_FILE = System.getProperty("user.dir") + "/alia-config.json";
    
    public SettingsManager() {
        createConfigDirectory();
        loadSettings();
        loadApiKeys();
    }
    
    private void createConfigDirectory() {
        try {
            Path configPath = Paths.get(CONFIG_DIR);
            if (!Files.exists(configPath)) {
                Files.createDirectories(configPath);
            }
        } catch (IOException e) {
            System.err.println("Failed to create config directory: " + e.getMessage());
        }
    }
    
    private void loadSettings() {
        settings = new Properties();
        try {
            File file = new File(SETTINGS_FILE);
            if (file.exists()) {
                try (FileInputStream fis = new FileInputStream(file)) {
                    settings.load(fis);
                }
            } else {
                // Create default settings
                setDefaultSettings();
                saveSettings();
            }
        } catch (IOException e) {
            System.err.println("Failed to load settings: " + e.getMessage());
            setDefaultSettings();
        }
    }
    
    private void loadApiKeys() {
        apiKeys = new Properties();
        try {
            File file = new File(API_KEYS_FILE);
            if (file.exists()) {
                try (FileInputStream fis = new FileInputStream(file)) {
                    apiKeys.load(fis);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load API keys: " + e.getMessage());
        }
    }
    
    private void setDefaultSettings() {
        settings.setProperty("ai_provider", "gemini");
        settings.setProperty("theme", "dark");
        settings.setProperty("auto_save_chats", "true");
        settings.setProperty("terminal_font_size", "12");
        settings.setProperty("chat_font_size", "14");
        // Models - Using latest fast models
        settings.setProperty("gemini_model", "gemini-2.0-flash-exp");
        settings.setProperty("openai_model", "gpt-3.5-turbo");
    }
    
    public void saveSettings() {
        try {
            try (FileOutputStream fos = new FileOutputStream(SETTINGS_FILE)) {
                settings.store(fos, "ALIA Settings - Safe to edit");
            }
        } catch (IOException e) {
            System.err.println("Failed to save settings: " + e.getMessage());
        }
    }
    
    public void saveApiKeys() {
        try {
            try (FileOutputStream fos = new FileOutputStream(API_KEYS_FILE)) {
                apiKeys.store(fos, "ALIA API Keys - Keep this file secure!");
            }
            
            // Set file permissions to be readable only by owner
            File file = new File(API_KEYS_FILE);
            file.setReadable(false, false);
            file.setReadable(true, true);
            file.setWritable(false, false);
            file.setWritable(true, true);
            
        } catch (IOException e) {
            System.err.println("Failed to save API keys: " + e.getMessage());
        }
    }
    
    // Settings getters and setters
    public String getAiProvider() {
        return settings.getProperty("ai_provider", "gemini");
    }
    
    public void setAiProvider(String provider) {
        settings.setProperty("ai_provider", provider);
    }
    
    public String getTheme() {
        return settings.getProperty("theme", "dark");
    }
    
    public void setTheme(String theme) {
        settings.setProperty("theme", theme);
    }
    
    public boolean isAutoSaveChats() {
        return Boolean.parseBoolean(settings.getProperty("auto_save_chats", "true"));
    }
    
    public void setAutoSaveChats(boolean autoSave) {
        settings.setProperty("auto_save_chats", String.valueOf(autoSave));
    }
    
    public int getTerminalFontSize() {
        return Integer.parseInt(settings.getProperty("terminal_font_size", "12"));
    }
    
    public void setTerminalFontSize(int size) {
        settings.setProperty("terminal_font_size", String.valueOf(size));
    }
    
    public int getChatFontSize() {
        return Integer.parseInt(settings.getProperty("chat_font_size", "14"));
    }
    
    public void setChatFontSize(int size) {
        settings.setProperty("chat_font_size", String.valueOf(size));
    }
    
    // Model settings
    public String getGeminiModel() {
        return settings.getProperty("gemini_model", "gemini-2.0-flash-exp");
    }
    
    public void setGeminiModel(String model) {
        settings.setProperty("gemini_model", model);
    }
    
    public String getOpenAiModel() {
        return settings.getProperty("openai_model", "gpt-3.5-turbo");
    }
    
    public void setOpenAiModel(String model) {
        settings.setProperty("openai_model", model);
    }
    
    // API Keys getters and setters
    public String getGeminiApiKey() {
        return apiKeys.getProperty("gemini_api_key", "");
    }
    
    public void setGeminiApiKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            apiKeys.remove("gemini_api_key");
        } else {
            apiKeys.setProperty("gemini_api_key", key.trim());
        }
    }
    
    public String getOpenAiApiKey() {
        return apiKeys.getProperty("openai_api_key", "");
    }
    
    public void setOpenAiApiKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            apiKeys.remove("openai_api_key");
        } else {
            apiKeys.setProperty("openai_api_key", key.trim());
        }
    }
    
    public String getCurrentApiKey() {
        String provider = getAiProvider();
        switch (provider) {
            case "gemini":
                return getGeminiApiKey();
            case "openai":
                return getOpenAiApiKey();
            default:
                return "";
        }
    }
    
    public boolean hasValidApiKey() {
        return !getCurrentApiKey().isEmpty();
    }
    
    // Get config directory for other uses
    public String getConfigDirectory() {
        return CONFIG_DIR;
    }
    
    // Sync to backend config so Python reads latest provider/model/api keys
    public void syncToBackendConfig() {
        try {
            String provider = getAiProvider();
            String geminiKey = getGeminiApiKey();
            String openaiKey = getOpenAiApiKey();
            String geminiModel = getGeminiModel();
            String openaiModel = getOpenAiModel();
            
            StringBuilder json = new StringBuilder();
            json.append("{\n");
            json.append("  \"ai_provider\": \"").append(provider).append("\",\n");
            // Keep legacy api_key for compatibility (prefer provider-specific)
            String legacy = provider.equals("gemini") ? geminiKey : openaiKey;
            json.append("  \"api_key\": \"").append(escapeJson(legacy)).append("\",\n");
            json.append("  \"gemini_api_key\": \"").append(escapeJson(geminiKey)).append("\",\n");
            json.append("  \"openai_api_key\": \"").append(escapeJson(openaiKey)).append("\",\n");
            json.append("  \"personality\": \"friendly_waifu\",\n");
            json.append("  \"terminal_timeout\": ").append(getTerminalFontSize() > 0 ? 30 : 30).append(",\n");
            json.append("  \"max_output_lines\": 1000,\n");
            json.append("  \"gemini_model\": \"").append(escapeJson(geminiModel)).append("\",\n");
            json.append("  \"openai_model\": \"").append(escapeJson(openaiModel)).append("\"\n");
            json.append("}\n");
            
            try (FileWriter fw = new FileWriter(BACKEND_CONFIG_FILE)) {
                fw.write(json.toString());
            }
        } catch (IOException e) {
            System.err.println("Failed to sync backend config: " + e.getMessage());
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
    
    // ========================================
    // Additional Methods for FXML Controllers
    // ========================================
    
    public String getAIProvider() {
        return getAiProvider();
    }
    
    public void setAIProvider(String provider) {
        setAiProvider(provider);
    }
    
    public String getAPIKey() {
        String provider = getAiProvider();
        if ("gemini".equals(provider)) {
            return getGeminiApiKey();
        } else if ("openai".equals(provider)) {
            return getOpenAiApiKey();
        }
        return "";
    }
    
    public void setAPIKey(String key) {
        String provider = getAiProvider();
        if ("gemini".equals(provider)) {
            setGeminiApiKey(key);
        } else if ("openai".equals(provider)) {
            setOpenAiApiKey(key);
        }
    }
    
    public String getModel() {
        String provider = getAiProvider();
        if ("gemini".equals(provider)) {
            return getGeminiModel();
        } else if ("openai".equals(provider)) {
            return getOpenAiModel();
        }
        return "gemini-2.0-flash-exp";
    }
    
    public void setModel(String model) {
        String provider = getAiProvider();
        if ("gemini".equals(provider)) {
            setGeminiModel(model);
        } else if ("openai".equals(provider)) {
            setOpenAiModel(model);
        }
    }
    
    public int getTerminalTimeout() {
        return Integer.parseInt(settings.getProperty("terminal.timeout", "30"));
    }
    
    public void setTerminalTimeout(int timeout) {
        settings.setProperty("terminal.timeout", String.valueOf(timeout));
    }
    
    public int getMaxOutputLines() {
        return Integer.parseInt(settings.getProperty("terminal.max_lines", "1000"));
    }
    
    public void setMaxOutputLines(int lines) {
        settings.setProperty("terminal.max_lines", String.valueOf(lines));
    }
    
    public boolean isShowMascot() {
        return Boolean.parseBoolean(settings.getProperty("ui.show_mascot", "true"));
    }
    
    public void setShowMascot(boolean show) {
        settings.setProperty("ui.show_mascot", String.valueOf(show));
    }
    
    public boolean isDarkMode() {
        return Boolean.parseBoolean(settings.getProperty("ui.dark_mode", "false"));
    }
    
    public void setDarkMode(boolean dark) {
        settings.setProperty("ui.dark_mode", String.valueOf(dark));
    }
}