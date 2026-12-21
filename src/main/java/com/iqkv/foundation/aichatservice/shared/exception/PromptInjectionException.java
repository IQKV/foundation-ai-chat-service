package com.iqkv.foundation.aichatservice.shared.exception;

/**
 * Thrown when a chat message is rejected by the prompt-injection guard.
 *
 * <p>Caught by {@code GlobalExceptionHandler}, which maps it to HTTP 400 with a
 * generic RFC-7807 problem detail body. The matched rule is carried for logging
 * only and is deliberately never echoed back to the caller.
 */
public class PromptInjectionException extends RuntimeException {

  private final String rule;

  public PromptInjectionException(final String rule) {
    super("Chat message rejected by prompt-injection guard: rule=" + rule);
    this.rule = rule;
  }

  public String getRule() {
    return rule;
  }
}
