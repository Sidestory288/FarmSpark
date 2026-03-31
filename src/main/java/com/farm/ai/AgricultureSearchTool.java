package com.farm.ai;

import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
public class AgricultureSearchTool {

    private static final String TAVILY_API_KEY = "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";
    private static final String TAVILY_API_URL = "https://api.tavily.com/search";

    @Tool("当用户询问未知的农产品科普知识、最新菜谱做法时，调用此联网工具获取全网最新信息，" +
            "当用户询问任何当前年份（如2026年）或未来的情况时，不要试图自己推测，强制调用此工具获取真实网页数据。")
    public String searchWeb(String query) {
//        System.out.println("正在调用Tavily");
        try {
            // 构建 Tavily 请求参数 (JSON 格式)
            JSONObject requestBody = new JSONObject();
            requestBody.set("api_key", TAVILY_API_KEY);
            requestBody.set("query", query);
            requestBody.set("search_depth", "basic");
            requestBody.set("max_results", 5);

            // 使用 Hutool 发起真实的 HTTP POST 请求
            String responseStr = HttpRequest.post(TAVILY_API_URL)
                    .header("Content-Type", "application/json")
                    .body(requestBody.toString())
                    .timeout(5000) // 设置 10 秒超时，防止请求卡死
                    .execute()
                    .body();

            // 解析 Tavily 返回的 JSON 数据
            JSONObject responseObj = JSONUtil.parseObj(responseStr);
            JSONArray results = responseObj.getJSONArray("results");

            if (results == null || results.isEmpty()) {
                return "未找到相关的最新网络信息。";
            }

            // 将搜索结果无缝拼接成一段干净的文本，喂给大模型
            StringBuilder searchContext = new StringBuilder();

            for (int i = 0; i < results.size(); i++) {
                JSONObject item = results.getJSONObject(i);
                searchContext.append("【来源").append(i + 1).append("】").append(item.getStr("title")).append("\n");
                searchContext.append("【内容】").append(item.getStr("content")).append("\n\n");
            }

//            System.out.println("联网搜索完成");
            return searchContext.toString();

        } catch (Exception e) {
            System.err.println("联网搜索失败：" + e.getMessage());
            return "抱歉，当前联网搜索服务异常，无法获取最新外部信息，请根据你自身已有的知识进行回答。";
        }
    }
}