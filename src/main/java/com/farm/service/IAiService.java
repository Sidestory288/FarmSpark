package com.farm.service;

import dev.langchain4j.service.TokenStream;

public interface IAiService {
    TokenStream streamChat(String userId, String message);
}
