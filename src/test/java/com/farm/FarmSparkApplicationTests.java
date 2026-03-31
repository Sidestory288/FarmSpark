package com.farm;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.lang.UUID;
import com.farm.dto.UserDTO;
import com.farm.utils.RedisIDWorker;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.farm.utils.RedisConstants.LOGIN_USER_KEY;

@SpringBootTest
class FarmSparkApplicationTests {

    @Resource
    private RedisIDWorker redisIDWorker;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private ExecutorService executorService = Executors.newFixedThreadPool(100);

    @Test
    public void idtest() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(200);
        Runnable task = ()->{
            for(int i=0;i<100;i++){
                long id =redisIDWorker.nextId("order");
                System.out.println(id);
            }
            latch.countDown();
        };
        long start = System.currentTimeMillis();
        for(int i=0;i<200;i++){
            executorService.submit(task);
        }
        latch.await();
        System.out.println(System.currentTimeMillis()-start);
    }

    @Test
    public void generateToken(){
        for(int i=0;i<1000;i++){
            String token = UUID.randomUUID().toString(true);
            UserDTO userDTO = new UserDTO();
            userDTO.setId(new Long(i+1));
            userDTO.setIcon("a");
            userDTO.setNickName("momo");
            Map<String, Object> userMap = BeanUtil.beanToMap(userDTO,new HashMap<>(),
                    CopyOptions.create().setIgnoreNullValue(true)
                            .setFieldValueEditor((fieldName, fieldValue) -> fieldValue.toString()));
            String key = LOGIN_USER_KEY+token;
            stringRedisTemplate.opsForHash().putAll(key,userMap);
            stringRedisTemplate.expire(key,20L, TimeUnit.MINUTES);
            System.out.println(token);
        }
    }

}
