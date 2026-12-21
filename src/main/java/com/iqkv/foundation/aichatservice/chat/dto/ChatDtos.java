package com.iqkv.foundation.aichatservice.chat.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.iqkv.foundation.aichatservice.chat.MessageRole;

public final class ChatDtos {

  private ChatDtos() {
  }

  /**
   * Request to send a message. {@code sessionId} is nullable — null means create a new session.
   */
  public record SendMessageRequest(UUID sessionId, @NotBlank String content, String model) {
  }

  public record ChatResponse(UUID sessionId, String sessionTitle, String reply, String model, Instant timestamp) {
  }

  public record SessionResponse(UUID id, UUID userId, String title, String model, Instant createdAt,
                                Instant updatedAt) {
  }

  public record SessionListResponse(List<SessionResponse> items, long totalElements) {
  }

  public record MessageResponse(UUID id, UUID sessionId, MessageRole role, String content, Instant createdAt) {
  }

  public record MessageListResponse(List<MessageResponse> items, long totalElements) {
  }
}
