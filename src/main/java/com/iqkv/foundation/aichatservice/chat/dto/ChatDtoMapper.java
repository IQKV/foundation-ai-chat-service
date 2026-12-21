package com.iqkv.foundation.aichatservice.chat.dto;

import com.iqkv.foundation.aichatservice.chat.ChatMessage;
import com.iqkv.foundation.aichatservice.chat.ChatSession;

public final class ChatDtoMapper {

  private ChatDtoMapper() {
  }

  public static ChatDtos.SessionResponse toSessionResponse(final ChatSession session) {
    return new ChatDtos.SessionResponse(
        session.getId(),
        session.getUserId(),
        session.getTitle(),
        session.getModel(),
        session.getCreatedAt(),
        session.getUpdatedAt()
    );
  }

  public static ChatDtos.MessageResponse toMessageResponse(final ChatMessage message) {
    return new ChatDtos.MessageResponse(
        message.getId(),
        message.getSessionId(),
        message.getRole(),
        message.getContent(),
        message.getCreatedAt()
    );
  }
}
