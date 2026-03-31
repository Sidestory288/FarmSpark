package com.farm.service.impl;

import cn.hutool.core.util.BooleanUtil;
import com.farm.dto.Result;
import com.farm.entity.Farm;
import com.farm.mapper.FarmMapper;
import com.farm.service.IFarmService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.farm.utils.CacheClient;
import com.farm.utils.RedisConstants;
import com.farm.utils.UserHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

import static com.farm.utils.RedisConstants.*;

@Service
public class FarmServiceImpl extends ServiceImpl<FarmMapper, Farm> implements IFarmService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private CacheClient cacheClient;

    @Override
    public Result queryById(Long id) {
        //解决穿透：
        Farm farm = cacheClient.get(CACHE_FARM_KEY,id, Farm.class,this::getById, CACHE_FARM_TTL,TimeUnit.MINUTES);
        //解决击穿：（逻辑过期）
        //Farm farm = cacheClient.querySafe(CACHE_FARM_KEY,id, Farm.class,this::getById,CACHE_FARM_TTL, TimeUnit.MINUTES);
        if (farm == null) {
            return Result.fail("店铺不存在");
        }
        return Result.ok(farm);
    }

    @Override
    public Result update(Farm farm) {
        Long id = farm.getId();
        if(id == null) {
            return Result.fail("查询的农场不存在!");
        }
        Long userId = UserHolder.getUser().getId();
        if(userId == null|| !userId.equals(farm.getOwnerId())) {
            return Result.fail("你没有相关权限");
        }
        updateById(farm);
        stringRedisTemplate.delete(RedisConstants.CACHE_FARM_KEY + id);
        return Result.ok();
    }

    @Override
    public Result saveFarm(Farm farm) {
        Long userId = UserHolder.getUser().getId();
        if(userId == null) {
            return Result.fail("请先登陆");
        }
        if(!userId.equals(farm.getOwnerId())){
            return  Result.fail("你只能注册你自己的农场");
        }
        this.save(farm);
        return Result.ok(farm.getId());
    }

    private boolean tryLock(String key){
        Boolean b = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
        return BooleanUtil.isTrue(b);
    }
    private void unLock(String key){
        stringRedisTemplate.delete(key);
    }
}
