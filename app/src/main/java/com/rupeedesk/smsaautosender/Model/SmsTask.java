package com.rupeedesk.smsaautosender.model;

public class SmsTask {
    private String id;
    private String recipient;
    private String message;
    private boolean completed;

    public SmsTask() {}

    public SmsTask(String id, String recipient, String message, boolean completed) {
        this.id = id;
        this.recipient = recipient;
        this.message = message;
        this.completed = completed;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}