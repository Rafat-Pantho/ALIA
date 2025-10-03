package com.alia;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;

/**
 * ALIA - Arch Linux Intelligent Assistant
 * Main JavaFX Application class
 */
public class ALIAApp extends Application {
    private Object mainViewController;

    @Override
    public void start(Stage primaryStage) {
        try {
            // Load the main FXML view
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainView.fxml"));
            Parent root = loader.load();
            mainViewController = loader.getController();

            // Create scene with proper size
            Scene scene = new Scene(root, 1200, 800);
            
            // Apply default stylesheet (dark mode)
            try {
                scene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());
            } catch (Exception e) {
                System.err.println("Warning: Could not load stylesheet: " + e.getMessage());
            }

            // Configure the primary stage
            primaryStage.setTitle("ALIA - Arch Linux Intelligent Assistant");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(800);
            primaryStage.setMinHeight(600);

            // Set application icon
            try (InputStream icon = getClass().getResourceAsStream("/app logo 2.jpeg")) {
                if (icon != null) {
                    primaryStage.getIcons().add(new Image(icon));
                }
            } catch (Exception e) {
                System.err.println("Warning: Could not load application icon: " + e.getMessage());
            }

            // Handle application close
            primaryStage.setOnCloseRequest(e -> {
                if (mainViewController != null) {
                    try { 
                        // Use reflection to call shutdown if available
                        mainViewController.getClass().getMethod("shutdown").invoke(mainViewController); 
                    } catch (Exception ex) { 
                        // Method doesn't exist or other issue - ignore
                    }
                }
                Platform.exit();
            });

            // Show the application
            primaryStage.show();
            
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Failed to start ALIA: " + e.getMessage());
            Platform.exit();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
