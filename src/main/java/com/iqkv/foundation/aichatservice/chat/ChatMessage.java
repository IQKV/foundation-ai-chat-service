package com.iqkv.foundation.aichatservice.chat;

import java.time.Instant;
import java.util.UUID;

public class ChatMessage {

  private UUID id;
  private UUID sessionId;
  private MessageRole role;
  private String content;
  private Instant createdAt;

  public UUID getId() {
    return id;
  }

  public void setId(final UUID id) {
    this.id = id;
  }

  public UUID getSessionId() {
    return sessionId;
  }

  public void setSessionId(final UUID sessionId) {
    this.sessionId = sessionId;
  }

  public MessageRole getRole() {
    return role;
  }

  public void setRole(final MessageRole role) {
    this.role = role;
  }

  public String getContent() {
    return content;
  }

  public void setContent(final String content) {
    this.content = content;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(final Instant createdAt) {
    this.createdAt = createdAt;
  }
}
