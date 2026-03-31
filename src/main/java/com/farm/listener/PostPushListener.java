package com.farm.listener;

import com.farm.entity.PostPushMessage;
import com.farm.entity.Follow;
import com.farm.service.IFollowService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PostPushListener {

    @Autowired
    private IFollowService followService;
    @Autowired
    private StringRedisTemplate redisTemplate;

    // 限制每个用户的 Feed 流最大长度，节省 Redis 内存
    private static final int FEED_MAX_LENGTH = 100;

    @RabbitListener(queues = "post.push.queue")
    public void listenBlogPush(PostPushMessage message) {
        Long userId = message.getUserId();
        String postIdStr = message.getPostId().toString();
        Long currentTime = message.getCurrentTime();

        // 记录上次查询到的最后一个粉丝的ID
        long lastId = 0L;
        // 分批处理
        int batchSize = 1000;

        while (true) {
            // 分批查询粉丝 (防止 MySQL 深分页导致慢查询)
            List<Follow> follows = followService.query()
                    .eq("follow_user_id", userId)
                    .gt("id", lastId)
                    .orderByAsc("id")
                    .last("LIMIT " + batchSize)
                    .list();

            // 如果没数据了，说明推送完毕，退出循环
            if (follows == null || follows.isEmpty()) {
                break;
            }

            // 使用 Redis Pipeline 批量写入，极大降低网络 I/O 开销
            redisTemplate.executePipelined(new RedisCallback<Object>() {
                @Override
                public Object doInRedis(RedisConnection connection) throws DataAccessException {
                    for (Follow follow : follows) {
                        byte[] key = ("feed:" + follow.getUserId()).getBytes();

                        connection.zAdd(key, currentTime, postIdStr.getBytes());

                        // 只保留最新的 FEED_MAX_LENGTH 条动态，防止 Redis 内存撑爆
                        // - (FEED_MAX_LENGTH + 1) 表示删除排名在规定数量之外的老数据
                        connection.zRemRange(key, 0, -(FEED_MAX_LENGTH + 1));
                    }
                    return null; // Pipeline 要求返回 null
                }
            });

            // 更新游标
            lastId = follows.get(follows.size() - 1).getId();
        }
    }
}