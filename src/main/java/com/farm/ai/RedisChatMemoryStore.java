package com.farm.ai;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.farm.utils.RedisConstants.CHAT_MEMORY_KEY;
import static com.farm.utils.RedisConstants.CHAT_MEMORY_TIME;

@Component
public class RedisChatMemoryStore implements ChatMemoryStore {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String key = CHAT_MEMORY_KEY + memoryId;
        String json = stringRedisTemplate.opsForValue().get(key);

        if (json == null || json.isEmpty()) {
            return Collections.emptyList();
        }

        return ChatMessageDeserializer.messagesFromJson(json);
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String key = CHAT_MEMORY_KEY + memoryId;

        // 使用LangChain4j官方序列化器，将整个对话列表转为一个 JSON 字符串
        String json = ChatMessageSerializer.messagesToJson(messages);

        // 直接覆盖存入Redis
        stringRedisTemplate.opsForValue().set(key, json, CHAT_MEMORY_TIME, TimeUnit.HOURS);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        String key = CHAT_MEMORY_KEY + memoryId;
        stringRedisTemplate.delete(key);
    }
}