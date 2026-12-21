package com.iqkv.foundation.aichatservice.chat;

import java.util.List;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ChatMessageMapper {

  void insert(ChatMessage message);

  List<ChatMessage> findBySessionId(@Param("sessionId") UUID sessionId,
                                    @Param("limit") int limit,
                                    @Param("offset") int offset);

  long countBySessionId(@Param("sessionId") UUID sessionId);
}
