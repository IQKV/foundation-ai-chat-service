package com.iqkv.foundation.aichatservice.chat;

import java.util.UUID;

import com.iqkv.foundation.aichatservice.chat.dto.ChatDtos;

public interface ChatService {

  ChatDtos.ChatResponse chat(UUID actorId, String firstName, String lastName,
                             String planCode, ChatDtos.SendMessageRequest request);

  ChatDtos.SessionListResponse getSessions(UUID userId, int limit, int offset);

  ChatDtos.MessageListResponse getMessages(UUID sessionId, UUID actorId, int limit, int offset);

  void deleteSession(UUID sessionId, UUID actorId);

  ChatDtos.SessionListResponse getAllSessions(int limit, int offset);

  ChatDtos.MessageListResponse getAdminMessages(UUID sessionId, int limit, int offset);
}
