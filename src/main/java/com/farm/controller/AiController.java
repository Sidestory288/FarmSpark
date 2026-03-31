package com.farm.controller;

import com.farm.ai.AgricultureSearchTool;
import com.farm.ai.RedisChatMemoryStore;
import com.farm.service.IAiService;
import com.farm.utils.UserHolder;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.StreamingResponseHandler;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.output.Response;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private IAiService aiService;
    @Resource
    private StreamingChatLanguageModel streamingModel;
    @Resource
    private AgricultureSearchTool searchTool;
    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;
//    @Resource
//    private BuyerAssistant buyerAssistant;

//    @GetMapping("/ask")
//    public Result askAboutProduct(@RequestParam("question") String question) {
//        // 一行代码，底层会自动触发大模型思考 -> 调用 Tool 搜索 -> 返回最终润色结果
//        String answer = buyerAssistant.chat(question);
//        return Result.ok(answer);
//    }
//@GetMapping(value = "/ask/stream1", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
//public SseEmitter askStream(@RequestParam("message") String message) {
//
//    // 设置超时时间，这里设为 60 秒 (建议根据大模型响应速度适当调大)
//    SseEmitter emitter = new SseEmitter(60000L);
//    Long userId = UserHolder.getUser().getId();
//    try {
//        // 获取 TokenStream
//        TokenStream tokenStream = aiService.streamChat(userId.toString(), message);
//        // 将流式 Token 绑定到 SseEmitter
//        tokenStream
//                .onNext(token -> {
//                    try {
//                        // 每次模型吐出一个字，就推给前端
//                        emitter.send(token);
//                    } catch (Exception e) {
//                        emitter.completeWithError(e);
//                    }
//                })
//                .onComplete(response -> {
//                    // 对话全部生成完毕，关闭连接
//                    emitter.complete();
//                })
//                .onError(error -> {
//                    // 发生异常时关闭并报错（比如网络超时、API Key 欠费等）
//                    emitter.completeWithError(error);
//                })
//                .start(); // 别忘了调用 start() 启动流！
//
//    } catch (Exception e) {
//        emitter.completeWithError(e);
//    }
//
//    return emitter;
//}
    @GetMapping(value = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter askAboutProductStream(
            @RequestParam("question") String question) {

        SseEmitter emitter = new SseEmitter(120000L);
        Long userId = UserHolder.getUser().getId();
        // 开启异步线程
        CompletableFuture.runAsync(() -> {
            try {
                // 构建当前用户的 ChatMemory (从 Redis 加载历史记录)
                ChatMemory chatMemory = MessageWindowChatMemory.builder()
                        .id(userId)
                        .maxMessages(10)
                        .chatMemoryStore(redisChatMemoryStore) //挂载Redis存储
                        .build();

                //把买家的新问题加入到记忆中
                chatMemory.add(UserMessage.from(question));

                //直接调用 Tavily 联网搜索
                String searchContext = searchTool.searchWeb(question);

                //系统人设不进长期记忆，不占用redis空间
                SystemMessage systemMessage = SystemMessage.from(
                        "你是一个热情的助农产品科普专家与美食推荐官。\n" +
                                "请结合上下文记忆，并严格根据以下【最新联网检索结果】回答买家的【问题】。排版要清晰，多用可爱的Emoji表情 🍅🌽🥩。\n\n" +
                                "【最新联网检索结果】\n" + searchContext
                );

                //组装发给大模型的最终消息包
                List<ChatMessage> messagesToSend = new ArrayList<>();
                messagesToSend.add(systemMessage);
                messagesToSend.addAll(chatMemory.messages());

                //调用底层流式 API 生成
                streamingModel.generate(messagesToSend, new StreamingResponseHandler<AiMessage>() {
                    @Override
                    public void onNext(String token) {
                        try {
                            emitter.send(token);
                        } catch (Exception e) {
                            emitter.completeWithError(e);
                        }
                    }

                    @Override
                    public void onComplete(Response<AiMessage> response) {
                        //把大模型的回答写入Redis
                        chatMemory.add(response.content());
//                        System.out.println("记忆已同步");
                        emitter.complete();
                    }

                    @Override
                    public void onError(Throwable error) {
                        emitter.completeWithError(error);
                    }
                });

            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        });
        return emitter;
    }
}
