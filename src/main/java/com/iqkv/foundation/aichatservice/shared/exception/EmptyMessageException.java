package com.iqkv.foundation.aichatservice.shared.exception;

/**
 * Thrown when a chat message carries no visible text.
 *
 * <p>Covers input that is null, blank, or made only of invisible characters that normalisation
 * strips away. Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 400.
 */
public class EmptyMessageException extends RuntimeException {

  public EmptyMessageException() {
    super("Chat message must contain visible text");
  }
}
