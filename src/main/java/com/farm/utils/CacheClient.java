package com.farm.utils;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static com.farm.utils.RedisConstants.LOCK_FARM_KEY;

@Component
@Slf4j
public class CacheClient {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    private ExecutorService executorService = Executors.newFixedThreadPool(10);

    public void set(String key, Object value, Long time, TimeUnit timeUnit) {
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value),time,timeUnit);
    }

    public void setWithLogicalExpire(String key, Object value, Long time, TimeUnit timeUnit) {
        RedisData redisData = new RedisData();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(timeUnit.toSeconds(time)));
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(redisData));
    }

    //防止缓存穿透
    public <T,ID> T get(String keyPrefix, ID id, Class<T> clazz, Function<ID,T> function,Long time, TimeUnit timeUnit) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isNotBlank(json)) {
            return JSONUtil.toBean(json, clazz);//Redis里面直接查到了，返回
        }
        if (json != null) {
            return null;//redis里面查到空字符串，也就是之前的空缓存
        }
        T t = function.apply(id);//数据库查询
        if(t == null){
            stringRedisTemplate.opsForValue().set(key,"",time,timeUnit);
            return null;
        }//查到空，在redis里面设置空并返回
        this.set(key,t,time,timeUnit);//查到有，写入redis
        return t;//返回对象
    }
    //防止缓存击穿
    public <R,ID> R querySafe(String keyPrefix,ID id,Class<R> clazz,Function<ID,R> function,Long time, TimeUnit timeUnit) {
        String key = keyPrefix + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }//因为要做预热，所以如果存在则一定在redis里面，故redis里面没有则不存在
        RedisData redisData = JSONUtil.toBean(json, RedisData.class);
        LocalDateTime localDateTime =redisData.getExpireTime();
        R r = JSONUtil.toBean((JSONObject) redisData.getData(),clazz);//提取对象并拆解
        if(localDateTime.isAfter(LocalDateTime.now())){
            return r;
        }//还没过期直接返回对象，过期了更新对象：
        String lockKey = LOCK_FARM_KEY +id;
        if(tryLock(lockKey)){
            executorService.submit(()->{
                try{
                    R r1 = function.apply(id);//执行函数，查询数据库
                    this.setWithLogicalExpire(key,r1,time,timeUnit);//延长逻辑过期时间
                }catch (Exception e){
                    throw new RuntimeException(e);
                }finally {
                    unLock(lockKey);//拆锁
                }
            });
        }
        return r;//逻辑过期这一次还是返回旧数据
    }

    private boolean tryLock(String key){
        Boolean b = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
        return BooleanUtil.isTrue(b);
    }

    private void unLock(String key){
        stringRedisTemplate.delete(key);
    }
}
