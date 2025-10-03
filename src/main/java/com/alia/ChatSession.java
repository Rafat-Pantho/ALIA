package com.alia;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;

/**
 * Represents a chat session with ALIA
 */
public class ChatSession {
    private String name;
    private LocalDateTime createdAt;
    private LocalDateTime lastModified;
    private List<Object> messages; // Use Object instead of Node to avoid module issues
    
    public ChatSession(String name) {
        this.name = name;
        this.createdAt = LocalDateTime.now();
        this.lastModified = LocalDateTime.now();
        this.messages = new ArrayList<>();
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
        this.lastModified = LocalDateTime.now();
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public LocalDateTime getLastModified() {
        return lastModified;
    }
    
    public void updateLastModified() {
        this.lastModified = LocalDateTime.now();
    }
    
    public List<Object> getMessages() {
        return messages;
    }
    
    public void setMessages(List<Object> messages) {
        this.messages = messages;
        updateLastModified();
    }
    
    public void addMessage(Object message) {
        this.messages.add(message);
        updateLastModified();
    }
    
    public String getFormattedTime() {
        return lastModified.format(DateTimeFormatter.ofPattern("MMM dd, HH:mm"));
    }
    
    @Override
    public String toString() {
        return name;
    }
}