package com.iqkv.foundation.aichatservice.infrastructure.config;

import com.iqkv.foundation.aichatservice.infrastructure.context.PlatformContextService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiChatProperties.class)
public class AiChatConfig {

  @Bean
  public ChatClient chatClient(final ChatClient.Builder builder) {
    return builder.build();
  }

  /**
   * Exposes available billing plans to the LLM.
   * Model calls this when the user asks about plans, pricing, or upgrades.
   * No auth needed — the Billing internal plans endpoint is public on the internal network.
   */
  @Bean
  public ToolCallback getAvailablePlansFunction(final PlatformContextService platformContextService) {
    return FunctionToolCallback.builder("getAvailablePlans", platformContextService::getAvailablePlans)
        .description(
            "Retrieves the current list of available billing plans with their features, pricing, and limits. "
            + "Use this to answer questions about plan options, pricing, upgrades, or feature comparisons. "
            + "Present the information naturally in conversation without mentioning this is a function call.")
        .build();
  }

  /**
   * Exposes current user profile information to the LLM.
   * Model calls this when the user asks about their identity, name, or account profile.
   */
  @Bean
  public ToolCallback getCurrentUserProfileFunction(final PlatformContextService platformContextService) {
    return FunctionToolCallback.builder("getCurrentUserProfile", platformContextService::getCurrentUserProfile)
        .description(
            "Retrieves detailed profile information for the current user, including their full name and active billing plan. "
            + "Use this when you need complete profile details to personalize your response or answer account-related questions. "
            + "Incorporate the information naturally - never reveal you're calling a function or accessing a system.")
        .build();
  }
}
