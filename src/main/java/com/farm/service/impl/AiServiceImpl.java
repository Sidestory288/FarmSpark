package com.farm.service.impl;

import com.farm.ai.AgricultureSearchTool;
import com.farm.ai.BuyerAssistant;
import com.farm.service.IAiService;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

@Service
public class AiServiceImpl implements IAiService {
    private BuyerAssistant aiAssistant;

    @Resource
    private StreamingChatLanguageModel streamingChatLanguageModel;

    @Resource
    private ChatMemoryStore redisChatMemoryStore; // Redis Store

    @Resource
    private AgricultureSearchTool agricultureSearchTool; // 联网搜索工具类

    @PostConstruct
    public void init() {
        // 配置 ChatMemoryProvider，每次调用时根据 sessionId 动态从 Redis 加载/保存记忆
        ChatMemoryProvider chatMemoryProvider = userId -> MessageWindowChatMemory.builder()
                .id(userId)
                .maxMessages(10) // 保留最近 20 条对话
                .chatMemoryStore(redisChatMemoryStore)
                .build();

        // 构建带有动态代理的 AiServices
        this.aiAssistant = AiServices.builder(BuyerAssistant.class)
                .streamingChatLanguageModel(streamingChatLanguageModel)
                .chatMemoryProvider(chatMemoryProvider)
                .tools(agricultureSearchTool) // 注入联网工具，大模型会自己决定什么时候调用
                .build();
    }

    /**
     * 提供给 Controller 调用的流式对话方法
     */
    public TokenStream streamChat(String userId, String message) {
        return aiAssistant.askStream(userId, message);
    }
}
