package com.alia.controller;

import com.alia.SettingsManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class SettingsController {
    
    // AI Provider Controls
    @FXML private ComboBox<String> aiProviderCombo;
    @FXML private PasswordField apiKeyField;
    @FXML private TextField modelField;
    @FXML private ComboBox<String> personalityCombo;
    
    // Terminal Controls
    @FXML private Spinner<Integer> timeoutSpinner;
    @FXML private Spinner<Integer> maxLinesSpinner;
    @FXML private CheckBox showTerminalCheck;
    
    // Appearance Controls
    @FXML private CheckBox darkModeCheck;
    @FXML private CheckBox showMascotCheck;
    @FXML private RadioButton autoThemeRadio;
    @FXML private RadioButton lightThemeRadio;
    @FXML private RadioButton darkThemeRadio;
    @FXML private CheckBox alwaysOnTopCheck;
    @FXML private CheckBox minimizeToTrayCheck;
    
    // Advanced Controls
    @FXML private CheckBox debugModeCheck;
    @FXML private CheckBox developerModeCheck;
    @FXML private TextField backendPortField;
    @FXML private CheckBox autoRestartCheck;
    
    private SettingsManager settingsManager;
    private MainViewController mainViewController;
    private ToggleGroup themeToggleGroup;
    
    @FXML
    public void initialize() {
        settingsManager = new SettingsManager();
        
        // Set up toggle group for theme radio buttons
        themeToggleGroup = new ToggleGroup();
        if (autoThemeRadio != null) autoThemeRadio.setToggleGroup(themeToggleGroup);
        if (lightThemeRadio != null) lightThemeRadio.setToggleGroup(themeToggleGroup);
        if (darkThemeRadio != null) darkThemeRadio.setToggleGroup(themeToggleGroup);
        
        // Populate provider choices
        if (aiProviderCombo != null) {
            aiProviderCombo.getItems().setAll("gemini", "openai", "local");
        }
        
        // Populate personality choices
        if (personalityCombo != null) {
            personalityCombo.getItems().setAll(
                "professional", "friendly", "casual", "technical", 
                "friendly_waifu_tsundere", "helpful_assistant"
            );
        }
        
        // Initialize spinners value factories
        if (timeoutSpinner != null) {
            timeoutSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 300, 30));
        }
        if (maxLinesSpinner != null) {
            maxLinesSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(100, 10000, 1000));
        }
        
        loadSettings();
    }
    
    /**
     * Set reference to the main controller for theme switching
     */
    public void setMainViewController(MainViewController mainViewController) {
        this.mainViewController = mainViewController;
    }
    
    private void loadSettings() {
        // AI Provider settings
        String aiProvider = settingsManager.getAIProvider();
        if (aiProvider != null && !aiProvider.isEmpty() && aiProviderCombo != null) {
            aiProviderCombo.setValue(aiProvider);
        } else if (aiProviderCombo != null) {
            aiProviderCombo.setValue("gemini");
        }
        
        String apiKey = settingsManager.getAPIKey();
        if (apiKey != null && apiKeyField != null) {
            apiKeyField.setText(apiKey);
        }
        
        String model = settingsManager.getModel();
        if (model != null && !model.isEmpty() && modelField != null) {
            modelField.setText(model);
        } else if (modelField != null) {
            modelField.setText("gemini-2.5-flash");
        }
        
        // Personality setting - use default since getPersonality() doesn't exist
        if (personalityCombo != null) {
            personalityCombo.setValue("friendly_waifu_tsundere");
        }
        
        // Terminal settings
        int timeout = settingsManager.getTerminalTimeout();
        if (timeoutSpinner != null && timeoutSpinner.getValueFactory() != null) {
            timeoutSpinner.getValueFactory().setValue(timeout);
        }
        
        int maxLines = settingsManager.getMaxOutputLines();
        if (maxLinesSpinner != null && maxLinesSpinner.getValueFactory() != null) {
            maxLinesSpinner.getValueFactory().setValue(maxLines);
        }
        
        // Appearance settings
        boolean isDarkMode = settingsManager.isDarkMode();
        if (darkModeCheck != null) {
            darkModeCheck.setSelected(isDarkMode);
        }
        
        boolean showMascot = settingsManager.isShowMascot();
        if (showMascotCheck != null) {
            showMascotCheck.setSelected(showMascot);
        }
        
        // Set theme radio buttons
        if (isDarkMode && darkThemeRadio != null) {
            darkThemeRadio.setSelected(true);
        } else if (!isDarkMode && lightThemeRadio != null) {
            lightThemeRadio.setSelected(true);
        } else if (autoThemeRadio != null) {
            autoThemeRadio.setSelected(true);
        }
        
        // Advanced settings (with defaults)
        if (backendPortField != null) {
            backendPortField.setText("8080");
        }
        if (showTerminalCheck != null) {
            showTerminalCheck.setSelected(true);
        }
        if (debugModeCheck != null) {
            debugModeCheck.setSelected(false);
        }
        if (developerModeCheck != null) {
            developerModeCheck.setSelected(false);
        }
        if (alwaysOnTopCheck != null) {
            alwaysOnTopCheck.setSelected(false);
        }
        if (minimizeToTrayCheck != null) {
            minimizeToTrayCheck.setSelected(false);
        }
        if (autoRestartCheck != null) {
            autoRestartCheck.setSelected(true);
        }
    }
    
    /**
     * Save settings to config and apply theme changes
     */
    public boolean saveSettings() {
        try {
            // AI Provider settings
            if (aiProviderCombo != null && aiProviderCombo.getValue() != null) {
                String aiProvider = aiProviderCombo.getValue();
                if (!aiProvider.isEmpty()) {
                    settingsManager.setAIProvider(aiProvider);
                }
            }
            
            if (apiKeyField != null && apiKeyField.getText() != null) {
                String apiKey = apiKeyField.getText();
                if (!apiKey.isEmpty()) {
                    settingsManager.setAPIKey(apiKey);
                }
            }
            
            if (modelField != null && modelField.getText() != null) {
                String model = modelField.getText();
                if (!model.isEmpty()) {
                    settingsManager.setModel(model);
                }
            }
            
            if (personalityCombo != null && personalityCombo.getValue() != null) {
                // Personality is stored in backend config, not local settings
                // Just track the selection for now
            }
            
            // Terminal settings
            if (timeoutSpinner != null && timeoutSpinner.getValue() != null) {
                Integer timeout = timeoutSpinner.getValue();
                settingsManager.setTerminalTimeout(timeout);
            }
            
            if (maxLinesSpinner != null && maxLinesSpinner.getValue() != null) {
                Integer maxLines = maxLinesSpinner.getValue();
                settingsManager.setMaxOutputLines(maxLines);
            }
            
            // Appearance settings
            boolean wasDarkMode = settingsManager.isDarkMode();
            boolean isDarkMode = wasDarkMode;
            
            if (darkModeCheck != null) {
                isDarkMode = darkModeCheck.isSelected();
                settingsManager.setDarkMode(isDarkMode);
            } else if (darkThemeRadio != null && darkThemeRadio.isSelected()) {
                isDarkMode = true;
                settingsManager.setDarkMode(true);
            } else if (lightThemeRadio != null && lightThemeRadio.isSelected()) {
                isDarkMode = false;
                settingsManager.setDarkMode(false);
            }
            
            if (showMascotCheck != null) {
                settingsManager.setShowMascot(showMascotCheck.isSelected());
            }
            
            // Save configuration
            settingsManager.saveSettings();
            
            // Apply theme change if needed
            if (isDarkMode != wasDarkMode && mainViewController != null) {
                mainViewController.applyTheme();
            }
            
            return true;
            
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}