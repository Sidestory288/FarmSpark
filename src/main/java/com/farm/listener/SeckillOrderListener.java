package com.farm.listener;

import com.farm.entity.ProductOrder;
import com.farm.service.IProductOrderService;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class SeckillOrderListener {

    @Autowired
    private IProductOrderService productOrderService;
    @Autowired
    private RedissonClient redissonClient;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "seckill.order.queue", durable = "true"),
            exchange = @Exchange(name = "seckill.direct"),
            key = "order.create"
    ))
    public void listenSeckillOrder(ProductOrder productOrder) {
        Long userId = productOrder.getUserId();

        // 创建 Redisson 分布式锁，锁的粒度细化到用户级别，防止同一个用户的并发重复消费
        RLock lock = redissonClient.getLock("lock:order:" + userId);

        boolean isLock = lock.tryLock();
        if (!isLock) {
            // 获取锁失败，说明该用户正在被处理中，可能是重复投递的消息，直接丢弃
            log.warn("用户 {} 的订单正在处理中，触发防重放机制", userId);
            return;
        }

        try {
            // 获取到锁，调用 Service 层进行数据库的乐观锁扣减与下单
            productOrderService.createProductOrder(productOrder);

        } catch (Exception e) {
            log.error("处理订单失败，消息可能需要重试", e);
            throw e; // 抛出异常，触发 RabbitMQ 的重试机制
        } finally {
            // 4. 释放锁
            lock.unlock();
        }
    }
}
