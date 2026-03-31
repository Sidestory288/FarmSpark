package com.farm.config;

import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class AiConfig {

    private static final String BASE_URL= "https://api.deepseek.com/v1";
    private static final String API_KEY = "sk-853705e451134d62ab6d61fa9a523b0f";
//    private static final String API_KEY = "sk-0dfe2600646846cca50ce5ebfc0383d9";
    private static final String MODEL_NAME = "deepseek-chat";

    @Bean
    public ChatMemoryProvider chatMemoryProvider(ChatMemoryStore redisChatMemoryStore) {
        // 这里的 memoryId 通常是用户的 ID 或者 Session ID
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(20) // 保留最近的 20 条消息（包含用户的提问和AI的回答）
                .chatMemoryStore(redisChatMemoryStore) // 👈 挂载你的 Redis 存储！
                .build();
    }
    @Bean
    public StreamingChatLanguageModel streamingChatLanguageModel() {
        return OpenAiStreamingChatModel.builder()
                .baseUrl(BASE_URL) // DeepSeek 官方接口地址
                .apiKey(API_KEY)
                .modelName(MODEL_NAME) // 务必用 chat 模型
                .timeout(Duration.ofSeconds(60))
                .build();
    }
}
