package com.alia;

import javafx.scene.control.ListCell;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.geometry.Insets;

/**
 * Custom cell for displaying chat sessions in the history list
 */
public class ChatSessionCell extends ListCell<ChatSession> {
    
    private VBox content;
    private Label nameLabel;
    private Label timeLabel;
    private TextField editField;
    private boolean isEditing = false;
    
    public ChatSessionCell() {
        setupCell();
    }
    
    private void setupCell() {
        content = new VBox(2);
        content.setPadding(new Insets(8, 12, 8, 12));
        
        nameLabel = new Label();
        nameLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        nameLabel.setTextFill(Color.web("#ffffff"));
        
        timeLabel = new Label();
        timeLabel.setFont(Font.font("System", 11));
        timeLabel.setTextFill(Color.web("#aeaeb2"));
        
        editField = new TextField();
        editField.setVisible(false);
        editField.setManaged(false);
        
        content.getChildren().addAll(nameLabel, timeLabel, editField);
        
        // Double-click to edit
        setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                startEditing();
            }
        });
        
        // Enter to confirm edit, Escape to cancel
        editField.setOnAction(e -> confirmEdit());
        editField.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ENTER:
                    confirmEdit();
                    break;
                case ESCAPE:
                    cancelEdit();
                    break;
            }
        });
    }
    
    @Override
    protected void updateItem(ChatSession session, boolean empty) {
        super.updateItem(session, empty);
        
        if (empty || session == null) {
            setGraphic(null);
        } else {
            nameLabel.setText(session.getName());
            timeLabel.setText(session.getFormattedTime());
            
            // Highlight selected item
            if (isSelected()) {
                content.setStyle("-fx-background-color: #007aff; -fx-background-radius: 8;");
            } else {
                content.setStyle("-fx-background-color: transparent;");
            }
            
            setGraphic(content);
        }
    }
    
    private void startEditing() {
        if (getItem() == null) return;
        
        isEditing = true;
        editField.setText(getItem().getName());
        editField.setVisible(true);
        editField.setManaged(true);
        nameLabel.setVisible(false);
        nameLabel.setManaged(false);
        editField.requestFocus();
        editField.selectAll();
    }
    
    private void confirmEdit() {
        if (!isEditing || getItem() == null) return;
        
        String newName = editField.getText().trim();
        if (!newName.isEmpty()) {
            getItem().setName(newName);
            nameLabel.setText(newName);
            timeLabel.setText(getItem().getFormattedTime());
        }
        
        cancelEdit();
    }
    
    @Override
    public void cancelEdit() {
        super.cancelEdit();
        isEditing = false;
        editField.setVisible(false);
        editField.setManaged(false);
        nameLabel.setVisible(true);
        nameLabel.setManaged(true);
    }
}