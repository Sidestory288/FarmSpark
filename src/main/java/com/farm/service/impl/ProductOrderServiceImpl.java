package com.farm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.farm.dto.Result;
import com.farm.entity.ProductOrder;
import com.farm.mapper.ProductOrderMapper;
import com.farm.service.IProductOrderService;
import com.farm.service.ISeckillProductService;
import com.farm.utils.RedisIDWorker;
import com.farm.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

@Service
@Slf4j
public class ProductOrderServiceImpl extends ServiceImpl<ProductOrderMapper, ProductOrder> implements IProductOrderService {

    @Autowired
    private ISeckillProductService seckillProductService;
    @Autowired
    private RedisIDWorker redisIDWorker;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private RabbitTemplate rabbitTemplate;

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;
    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    @Override
    public Result seckillProduct(Long productId) {
        Long userId = UserHolder.getUser().getId();

        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                productId.toString(),
                userId.toString()
        );
        int i = result.intValue();
        if (i != 0) {
            return Result.fail(i == 1 ? "手慢了，商品已被抢空" : "您已经参与过本次抢购了");
        }

        // 生成订单号并构建订单对象
        long orderId = redisIDWorker.nextId("order");
        ProductOrder productOrder = new ProductOrder();
        productOrder.setProductId(productId);
        productOrder.setId(orderId);
        productOrder.setUserId(userId);

        // 传入消息队列 (使用 try-catch 捕获异常，防止 MQ 宕机导致数据丢失不自知)
        try {
            rabbitTemplate.convertAndSend("seckill.direct", "order.create", productOrder);
        } catch (AmqpException e) {
            log.error("投递失败，用户 {} 抢购商品 {} 的订单 {} 发送失败", userId, productId, orderId, e);
            // 极端情况下：可以引入本地消息表记录失败消息，由定时任务重发补偿。
            return Result.fail("当前参与人数过多，请稍后重试");
        }

        return Result.ok(orderId);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void createProductOrder(ProductOrder productOrder) {
        Long userId = productOrder.getUserId();
        Long productId = productOrder.getProductId();

        // 防止重复下单
        int count = query().eq("user_id", userId).eq("product_id", productId).count();
        if(count > 0){
            log.warn("用户 {} 重复消费订单消息", userId);
            return;
        }

        // 扣减库存
        boolean success = seckillProductService.update()
                .setSql("stock = stock - 1")
                .eq("product_id", productId)
                .gt("stock", 0)
                .update();
        if(!success){
            log.warn("库存不足，扣减失败");
            return;
        }

        // 创建订单
        save(productOrder);
        log.info("订单 {} 创建成功", productOrder.getId());
    }
}
