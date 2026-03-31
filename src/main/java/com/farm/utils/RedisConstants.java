package com.farm.utils;

public class RedisConstants {
    public static final String LOGIN_CODE_KEY = "login:code:";
    public static final Long LOGIN_CODE_TTL = 2L;
    public static final String LOGIN_USER_KEY = "login:token:";
    public static final Long LOGIN_USER_TTL = 30L;

    public static final Long CACHE_FARM_TTL = 30L;
    public static final String CACHE_FARM_KEY = "cache:farm:";

    public static final String LOCK_FARM_KEY = "lock:farm:";

    public static final String SECKILL_STOCK_KEY = "seckill:stock:";
    public static final String POST_LIKED_KEY = "post:liked:";
    public static final String FEED_KEY = "feed:";
    public static final String USER_SIGN_KEY = "sign:";
    public static final String CHAT_MEMORY_KEY = "chat:memory:";
    public static final Long CHAT_MEMORY_TIME = 2L;
}
