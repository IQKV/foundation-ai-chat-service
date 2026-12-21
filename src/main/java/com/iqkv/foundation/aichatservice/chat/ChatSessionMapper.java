package com.iqkv.foundation.aichatservice.chat;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ChatSessionMapper {

  void insert(ChatSession session);

  void update(ChatSession session);

  void delete(@Param("id") UUID id);

  Optional<ChatSession> findById(@Param("id") UUID id);

  List<ChatSession> findByUserId(@Param("userId") UUID userId,
                                 @Param("limit") int limit,
                                 @Param("offset") int offset);

  long countByUserId(@Param("userId") UUID userId);

  List<ChatSession> findAll(@Param("limit") int limit, @Param("offset") int offset);

  long countAll();
}
