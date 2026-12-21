package com.iqkv.foundation.aichatservice.shared.exception;

import java.util.UUID;

public class ChatSessionNotFoundException extends ResourceNotFoundException {

  public ChatSessionNotFoundException(final UUID id) {
    super("Chat session not found: " + id);
  }
}
