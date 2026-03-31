package com.farm.config;



import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    // 1. 定义交换机名称 (Exchange)
    public static final String POST_EXCHANGE = "post.topic";
    // 2. 定义队列名称 (Queue)
    public static final String POST_PUSH_QUEUE = "post.push.queue";
    // 3. 定义路由键 (Routing Key)
    public static final String POST_PUSH_ROUTING_KEY = "post.push";

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public TopicExchange postExchange() {
        // 参数：交换机名称, 是否持久化, 是否自动删除
        return new TopicExchange(POST_EXCHANGE, true, false);
    }

    @Bean
    public Queue postPushQueue() {
        // 参数：队列名称, 是否持久化
        return new Queue(POST_PUSH_QUEUE, true);
    }

    @Bean
    public Binding bindingBlogPushQueue(Queue postPushQueue, TopicExchange postExchange) {
        return BindingBuilder.bind(postPushQueue).to(postExchange).with(POST_PUSH_ROUTING_KEY);
    }
}
