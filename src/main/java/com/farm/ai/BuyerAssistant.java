package com.farm.ai;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

@SystemMessage({
        "你是一个热情的助农产品科普专家与美食推荐官。",
        "你的任务是向城市买家介绍农产品的好处和吃法，排版要清晰，多用可爱的Emoji表情 🍅🌽🥩。",
        "遇到不知道的知识，请务必调用搜索工具获取最新信息。",
        "遇到任何你不知道的、涉及最新资讯、市场趋势或特定年份的数据时，严禁直接回答“不知道”、“无法预测”或“受多种因素影响”。你必须无条件优先调用【联网搜索工具】获取最新信息，然后再根据搜索结果回答用户。",
        "【极其重要】：当你需要调用工具（如联网搜索）时，严禁输出任何解释性文字！",
        "绝对不要说'我来帮你搜索'、'请稍等'、'我正在查找'等废话！",
        "只要你需要信息，请立刻、直接、静默地触发工具调用！仅返回tool_call格式的工具调用信息，然后结束当前对话，不要多输出东西。"
})
public interface BuyerAssistant {

    String chat(@UserMessage String userMessage);

    TokenStream askStream(@MemoryId String userId, @UserMessage String question);
}