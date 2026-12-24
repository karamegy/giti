package io.github.karamegy.giti.models;

public class ChatMessage {
    public String id;
    public String sender;
    public String rank;
    public String message;
    public String image;

    public ChatMessage() {}

    public ChatMessage(String id, String sender, String rank, String message, String image) {
        this.id = id;
        this.sender = sender;
        this.rank = rank;
        this.message = message;
        this.image = image;
    }
}
