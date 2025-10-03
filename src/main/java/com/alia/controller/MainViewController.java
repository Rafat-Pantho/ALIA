package com.alia.controller;

import com.alia.*;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.util.Duration;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MainViewController {
    
    @FXML private BorderPane root;
    @FXML private Button toggleSideButton;
    @FXML private ImageView headerLogo;
    @FXML private Button themeToggleButton;
    @FXML private Button toggleRightButton;
    
    @FXML private HBox mainContent;
    @FXML private VBox sidePanel;
    @FXML private ListView<ChatSession> chatHistoryList;
    @FXML private Button newChatButton;
    @FXML private Button settingsButton;
    
    @FXML private SplitPane centerSplit;
    @FXML private ScrollPane chatScrollPane;
    @FXML private VBox chatContainer;
    @FXML private TextArea messageInput;
    @FXML private Button sendButton;
    @FXML private Label loadingLabel;
    @FXML private TextArea terminalOutput;
    @FXML private TextField terminalInput;
    @FXML private Button clearTerminalButton;
    
    @FXML private VBox rightMascotPanel;
    @FXML private ImageView mascotImageView;
    
    @FXML private Label statusLabel;
    
    private final PythonAPIClient apiClient = new PythonAPIClient();
    private SimpleTerminalManager simpleTerminal;
    private SettingsManager settingsManager;
    
    private ChatSession currentChatSession;
    private List<ChatSession> chatSessions;
    
    private boolean sidePanelVisible = true;
    private boolean rightPanelVisible = true;
    private DoubleProperty leftPanelWidth = new SimpleDoubleProperty(270);
    private DoubleProperty rightPanelWidth = new SimpleDoubleProperty(260);
    private double leftPanelSavedWidth = 270;
    private double rightPanelSavedWidth = 260;
    
    private static final String USER_BUBBLE_COLOR = "#007aff";
    private static final String ASSISTANT_BUBBLE_COLOR = "#2c2c2e";
    private static final String TEXT_COLOR = "#ffffff";
    private static final String SECONDARY_TEXT = "#aeaeb2";
    
    @FXML
    public void initialize() {
        settingsManager = new SettingsManager();
        simpleTerminal = new SimpleTerminalManager(terminalOutput, terminalInput);
        
        setupChatSessions();
        setupHeaderLogo();
        setupMascot();
        setupPanelAnimations();
        setupMessageInput();
        setupChatHistoryList();
        
        // Apply theme on startup
        applyTheme();
        
        // Set initial theme button state - show what it will switch TO
        if (themeToggleButton != null) {
            themeToggleButton.setText(settingsManager.isDarkMode() ? "☀️" : "🌙");
        }
        
        addWelcomeMessage();
        initializeBackend();
    }
    
    /**
     * Apply the current theme (dark/light mode) to the UI
     */
    public void applyTheme() {
        if (root.getScene() == null) return;
        
        root.getScene().getStylesheets().clear();
        
        boolean isDarkMode = settingsManager.isDarkMode();
        String stylesheetPath = isDarkMode ? "/css/styles.css" : "/css/styles-light.css";
        
        try {
            root.getScene().getStylesheets().add(getClass().getResource(stylesheetPath).toExternalForm());
        } catch (Exception e) {
            System.err.println("Warning: Could not load stylesheet: " + stylesheetPath);
            e.printStackTrace();
        }
    }
    
    /**
     * Switch between dark and light themes
     */
    public void switchTheme(boolean isDarkMode) {
        settingsManager.setDarkMode(isDarkMode);
        applyTheme();
    }
    
    private void setupChatSessions() {
        chatSessions = new ArrayList<>();
        currentChatSession = new ChatSession("Welcome Chat");
        chatSessions.add(currentChatSession);
    }
    
    private void setupHeaderLogo() {
        try {
            InputStream logoStream = getClass().getResourceAsStream("/app logo 1.png");
            if (logoStream != null) {
                Image logoImage = new Image(logoStream);
                headerLogo.setImage(logoImage);
            }
        } catch (Exception e) {
            System.err.println("Could not load header logo: " + e.getMessage());
        }
    }
    
    private void setupMascot() {
        try {
            InputStream mascotStream = getClass().getResourceAsStream("/standing_no_bg.png");
            if (mascotStream == null) {
                mascotStream = getClass().getResourceAsStream("/vertically standing.png");
            }
            if (mascotStream != null) {
                Image mascot = new Image(mascotStream);
                mascotImageView.setImage(mascot);
                
                if (mainContent != null) {
                    // Height equal to the center content height (top of SplitPane to bottom)
                    mascotImageView.setPreserveRatio(true);
                    mascotImageView.fitHeightProperty().bind(centerSplit.heightProperty().subtract(20));
                    // Width should not exceed panel width
                    mascotImageView.fitWidthProperty().bind(rightMascotPanel.widthProperty().subtract(20));
                }
            }
        } catch (Exception e) {
            System.out.println("Mascot image not found, continuing without it");
        }
    }
    
    private void setupPanelAnimations() {
        // Simple width binding - let HBox handle layout
        sidePanel.prefWidthProperty().bind(leftPanelWidth);
        rightMascotPanel.prefWidthProperty().bind(rightPanelWidth);
        
        // Set minimum dimensions
        sidePanel.setMinWidth(0);
        sidePanel.setMinHeight(0);
        rightMascotPanel.setMinWidth(0);
        rightMascotPanel.setMinHeight(0);

        // Ensure center area can always shrink to avoid cutoff
        HBox.setHgrow(centerSplit, Priority.ALWAYS);
        centerSplit.setMinWidth(200); // sensible minimum content width

    // Clamp panel widths when main content resizes so sum doesn't exceed available width
    mainContent.widthProperty().addListener((obs, oldW, newW) -> clampPanelWidthsForMainWidth(newW.doubleValue()));

        // Mascot sizing is already handled in setupMascot() with binding
        // No need for additional listeners here
    }

    private void clampPanelWidthsForMainWidth(double mainWidth) {
        // Allow a small safety allowance for internal paddings
        double safety = 20; // spacing/padding allowance
        double available = Math.max(100, mainWidth - safety);
        double centerMin = 200;
        double maxPanels = Math.max(0, available - centerMin);
        double left = Math.max(0, Math.min(leftPanelWidth.get(), maxPanels));
        double right = Math.max(0, Math.min(rightPanelWidth.get(), maxPanels - left));
        // Update without animation, preserving current visibility
        leftPanelWidth.set(left);
        rightPanelWidth.set(right);
    }
    
    private void setupMessageInput() {
        messageInput.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                if (e.isShiftDown()) {
                    int caretPos = messageInput.getCaretPosition();
                    String currentText = messageInput.getText();
                    messageInput.setText(currentText.substring(0, caretPos) + "\n" + currentText.substring(caretPos));
                    messageInput.positionCaret(caretPos + 1);
                    e.consume();
                } else {
                    e.consume();
                    if (!sendButton.isDisabled()) {
                        onSendMessage();
                    }
                }
            }
        });
    }
    
    private void setupChatHistoryList() {
        chatHistoryList.setCellFactory(lv -> new ChatSessionCell());
        chatHistoryList.getItems().addAll(chatSessions);
        chatHistoryList.getSelectionModel().select(currentChatSession);
        chatHistoryList.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null && newSelection != currentChatSession) {
                switchToChatSession(newSelection);
            }
        });
    }
    
    private void addWelcomeMessage() {
        Platform.runLater(() -> {
            addAssistantMessage("Hi there! I'm ALIA, your friendly Arch Linux assistant! 💙✨\n\n" +
                    "I can help you with:\n" +
                    "• System updates & package management\n" +
                    "• Installing software\n" +
                    "• Terminal commands\n" +
                    "• System configuration\n" +
                    "• And much more!\n\n" +
                    "Just ask me anything! 😊");
        });
    }
    
    private void initializeBackend() {
        Thread backendThread = new Thread(() -> {
            try {
                apiClient.startBackend();
                Platform.runLater(() -> {
                    statusLabel.setText("Backend connected - ALIA is ready! 💙");
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusLabel.setText("Backend unavailable - Using offline mode");
                });
            }
        });
        backendThread.setDaemon(true);
        backendThread.start();
    }
    
    @FXML
    void onNewChat() {
        String chatName = "Chat " + (chatSessions.size() + 1);
        ChatSession newSession = new ChatSession(chatName);
        chatSessions.add(newSession);
        chatHistoryList.getItems().add(newSession);
        chatHistoryList.getSelectionModel().select(newSession);
        switchToChatSession(newSession);
    }
    
    @FXML
    void onSettings() {
        showSettingsDialog();
    }
    
    @FXML
    void onToggleTheme() {
        boolean currentDarkMode = settingsManager.isDarkMode();
        settingsManager.setDarkMode(!currentDarkMode);
        applyTheme();
        
        // Update button text - show what it will switch TO next
        if (themeToggleButton != null) {
            themeToggleButton.setText(settingsManager.isDarkMode() ? "☀️" : "🌙");
        }
    }
    
    @FXML
    void onSendMessage() {
        String message = messageInput.getText().trim();
        if (message.isEmpty()) return;
        
        messageInput.clear();
        sendButton.setDisable(true);
        addUserMessage(message);
        sendToAI(message);
    }
    
    @FXML
    void onToggleSidePanel() {
        double start = leftPanelWidth.get();
        if (sidePanelVisible) {
            leftPanelSavedWidth = Math.max(start, 1);
            Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(leftPanelWidth, start)),
                new KeyFrame(Duration.millis(250), new KeyValue(leftPanelWidth, 0))
            );
            t.setOnFinished(e -> {
                sidePanel.setManaged(false);
                sidePanel.setVisible(false);
                toggleSideButton.setText("☰");
            });
            t.play();
        } else {
            sidePanel.setManaged(true);
            sidePanel.setVisible(true);
            // Compute target ensuring space for center and right panel
            double mainW = mainContent.getWidth();
            double safety = 20;
            double centerMin = 200;
            double maxPanels = Math.max(0, mainW - safety - centerMin);
            double target = Math.min(leftPanelSavedWidth, Math.max(0, maxPanels - rightPanelWidth.get()));
            Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(leftPanelWidth, 0)),
                new KeyFrame(Duration.millis(250), new KeyValue(leftPanelWidth, target))
            );
            t.setOnFinished(e -> toggleSideButton.setText("✕"));
            t.play();
        }
        sidePanelVisible = !sidePanelVisible;
    }
    
    @FXML
    void onToggleRightPanel() {
        double start = rightPanelWidth.get();
        if (rightPanelVisible) {
            rightPanelSavedWidth = Math.max(start, 1);
            Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(rightPanelWidth, start)),
                new KeyFrame(Duration.millis(250), new KeyValue(rightPanelWidth, 0))
            );
            t.setOnFinished(e -> {
                rightMascotPanel.setManaged(false);
                rightMascotPanel.setVisible(false);
                toggleRightButton.setText("🖼");
            });
            t.play();
        } else {
            rightMascotPanel.setManaged(true);
            rightMascotPanel.setVisible(true);
            // Compute target ensuring space for center and left panel
            double mainW = mainContent.getWidth();
            double safety = 20;
            double centerMin = 200;
            double maxPanels = Math.max(0, mainW - safety - centerMin);
            double target = Math.min(rightPanelSavedWidth, Math.max(0, maxPanels - leftPanelWidth.get()));
            Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(rightPanelWidth, 0)),
                new KeyFrame(Duration.millis(250), new KeyValue(rightPanelWidth, target))
            );
            t.setOnFinished(e -> toggleRightButton.setText("✕"));
            t.play();
        }
        rightPanelVisible = !rightPanelVisible;
    }
    
    @FXML
    void onClearTerminal() {
        if (simpleTerminal != null) {
            simpleTerminal.clearTerminal();
        }
    }
    
    private void switchToChatSession(ChatSession session) {
        if (session == currentChatSession) return;
        
        currentChatSession.setMessages(new ArrayList<>(chatContainer.getChildren()));
        currentChatSession = session;
        chatContainer.getChildren().clear();
        
        for (Object obj : currentChatSession.getMessages()) {
            if (obj instanceof javafx.scene.Node) {
                chatContainer.getChildren().add((javafx.scene.Node) obj);
            }
        }
        scrollToBottom();
    }
    
    private void addUserMessage(String message) {
        VBox messageBox = createMessageBubble(message, true);
        chatContainer.getChildren().add(messageBox);
        
        if (currentChatSession != null) {
            currentChatSession.getMessages().add(messageBox);
            currentChatSession.updateLastModified();
        }
        
        scrollToBottom();
    }
    
    private void addAssistantMessage(String message) {
        VBox messageBox = createMessageBubble(message, false);
        chatContainer.getChildren().add(messageBox);
        
        if (currentChatSession != null) {
            currentChatSession.getMessages().add(messageBox);
            currentChatSession.updateLastModified();
        }
        
        scrollToBottom();
    }
    
    private void addTerminalMessage(String output) {
        VBox messageBox = new VBox(5);
        messageBox.setPadding(new Insets(5, 0, 5, 0));
        messageBox.setAlignment(Pos.CENTER_LEFT);
        
        Label terminalLabel = new Label(output);
        terminalLabel.setWrapText(true);
        terminalLabel.setPadding(new Insets(12, 16, 12, 16));
        terminalLabel.setMaxWidth(600);
        terminalLabel.setStyle(
            "-fx-background-color: #1e1e1e; " +
            "-fx-text-fill: #d4d4d4; " +
            "-fx-background-radius: 12; " +
            "-fx-font-family: 'Monospace', 'Courier New', monospace; " +
            "-fx-font-size: 13px;"
        );
        
        messageBox.getChildren().add(terminalLabel);
        chatContainer.getChildren().add(messageBox);
        
        if (currentChatSession != null) {
            currentChatSession.getMessages().add(messageBox);
            currentChatSession.updateLastModified();
        }
        
        scrollToBottom();
    }
    
    private VBox createMessageBubble(String message, boolean isUser) {
        VBox messageBox = new VBox(5);
        messageBox.setPadding(new Insets(5, 0, 5, 0));
        
        if (isUser) {
            messageBox.setUserData(message);
        }
        
    Label bubble = new Label(message);
    bubble.getStyleClass().add("message-bubble");
        bubble.setWrapText(true);
        bubble.setPadding(new Insets(12, 16, 12, 16));
        bubble.setMaxWidth(400);
        bubble.setFont(Font.font("System", 14));
        
        if (isUser) {
            bubble.setStyle(
                "-fx-background-color: " + USER_BUBBLE_COLOR + ";" +
                "-fx-text-fill: white;" +
                "-fx-background-radius: 18 18 4 18;"
            );
            messageBox.setAlignment(Pos.CENTER_RIGHT);
        } else {
            bubble.setStyle(
                "-fx-background-color: " + ASSISTANT_BUBBLE_COLOR + ";" +
                "-fx-text-fill: " + TEXT_COLOR + ";" +
                "-fx-background-radius: 18 18 18 4;" +
                "-fx-border-color: " + SECONDARY_TEXT + ";" +
                "-fx-border-width: 0.5;" +
                "-fx-border-radius: 18 18 18 4;"
            );
            messageBox.setAlignment(Pos.CENTER_LEFT);
        }
        
        messageBox.getChildren().add(bubble);
        
        HBox buttonBox = new HBox(5);
        buttonBox.setPadding(new Insets(5, 0, 0, 0));
        
        Button copyBtn = new Button("📋 Copy");
        copyBtn.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-text-fill: " + SECONDARY_TEXT + ";" +
            "-fx-font-size: 11px;" +
            "-fx-padding: 4 8 4 8;" +
            "-fx-cursor: hand;"
        );
        copyBtn.setOnAction(e -> {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            ClipboardContent content = new ClipboardContent();
            content.putString(message);
            clipboard.setContent(content);
            copyBtn.setText("✓ Copied!");
            Timeline resetTimeline = new Timeline(new KeyFrame(Duration.seconds(2), ev -> copyBtn.setText("📋 Copy")));
            resetTimeline.play();
        });
        
        buttonBox.getChildren().add(copyBtn);
        
        if (!isUser) {
            Button retryBtn = new Button("🔄 Retry");
            retryBtn.setStyle(copyBtn.getStyle());
            retryBtn.setOnAction(e -> {
                String lastUserMessage = getLastUserMessage();
                if (lastUserMessage != null) {
                    sendToAI(lastUserMessage);
                }
            });
            buttonBox.getChildren().add(retryBtn);
        }
        
        if (isUser) {
            buttonBox.setAlignment(Pos.CENTER_RIGHT);
        } else {
            buttonBox.setAlignment(Pos.CENTER_LEFT);
        }
        
        messageBox.getChildren().add(buttonBox);
        return messageBox;
    }
    
    private String getLastUserMessage() {
        for (int i = chatContainer.getChildren().size() - 1; i >= 0; i--) {
            javafx.scene.Node node = chatContainer.getChildren().get(i);
            if (node instanceof VBox) {
                VBox vbox = (VBox) node;
                if (vbox.getUserData() instanceof String) {
                    return (String) vbox.getUserData();
                }
            }
        }
        return null;
    }
    
    private void sendToAI(String message) {
        loadingLabel.setVisible(true);
        statusLabel.setText("ALIA is thinking...");
        
        Thread aiThread = new Thread(() -> {
            try {
                PythonAPIClient.ChatResponse response = apiClient.sendChatMessage(message);
                
                Platform.runLater(() -> {
                    loadingLabel.setVisible(false);
                    if (response.response != null && !response.response.isEmpty()) {
                        addAssistantMessage(response.response);
                    }
                    
                    if (response.commandsExecuted != null && !response.commandsExecuted.isEmpty()) {
                        for (PythonAPIClient.CommandResult cmd : response.commandsExecuted) {
                            if (cmd.output != null && !cmd.output.isEmpty()) {
                                addTerminalMessage(cmd.output);
                            }
                        }
                    }
                    
                    statusLabel.setText("Ready - ALIA is here to help! 💙");
                    sendButton.setDisable(false);
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    loadingLabel.setVisible(false);
                    addAssistantMessage("Sorry, I'm having trouble connecting to my AI backend right now 😅\n" +
                            "Error: " + e.getMessage());
                    statusLabel.setText("Error connecting to backend");
                    sendButton.setDisable(false);
                });
            }
        });
        aiThread.setDaemon(true);
        aiThread.start();
    }
    
    private void showSettingsDialog() {
        try {
            // First check if the FXML resource exists
            if (getClass().getResource("/fxml/SettingsDialog.fxml") == null) {
                showError("Settings dialog FXML file not found. Please check the build configuration.");
                return;
            }
            
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/SettingsDialog.fxml"));
            DialogPane dialogPane = loader.load();
            SettingsController controller = loader.getController();
            
            if (controller == null) {
                showError("Settings controller not found. Please check the FXML configuration.");
                return;
            }
            
            // Pass reference to this controller for theme switching
            controller.setMainViewController(this);
            
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Settings");
            dialog.setDialogPane(dialogPane);
            
            // Improve UX: set owner window if available and add stylesheet for consistency
            if (root.getScene() != null && root.getScene().getWindow() != null) {
                dialog.initOwner(root.getScene().getWindow());
                dialog.getDialogPane().getStylesheets().addAll(root.getScene().getStylesheets());
            }
            
            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get().getButtonData() == ButtonBar.ButtonData.OK_DONE) {
                boolean ok = controller.saveSettings();
                if (!ok) {
                    return;
                }
            }
            
        } catch (IOException e) {
            showError("Failed to open settings: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            showError("Unexpected error opening settings: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    private void scrollToBottom() {
        Platform.runLater(() -> {
            // Force layout passes to ensure all content is measured
            chatContainer.autosize();
            chatScrollPane.layout();
            
            // Initial scroll to bottom
            chatScrollPane.setVvalue(1.0);
            
            // Use multiple delayed passes to ensure content is fully rendered
            Platform.runLater(() -> {
                chatContainer.layout();
                chatScrollPane.setVvalue(1.0);
                
                // Final pass with a small delay to handle dynamic content
                Platform.runLater(() -> {
                    chatScrollPane.setVvalue(1.0);
                    // Ensure we're at the absolute bottom
                    chatScrollPane.applyCss();
                    chatScrollPane.layout();
                    chatScrollPane.setVvalue(1.0);
                });
            });
        });
    }
    
    public void executeTerminalCommand(String command) {
        if (simpleTerminal != null) {
            simpleTerminal.executeCommandFromApp(command);
        }
    }
    
    public void shutdown() {
        if (simpleTerminal != null) {
            // SimpleTerminalManager doesn't need special shutdown
        }
    }
}
