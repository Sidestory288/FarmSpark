package com.farm.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.farm.entity.FarmCategory;
import com.farm.mapper.FarmCategoryMapper;
import com.farm.service.IFarmCategoryService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FarmCategoryServiceImpl extends ServiceImpl<FarmCategoryMapper, FarmCategory> implements IFarmCategoryService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<FarmCategory> queryList() {
        String key = "farmType:list";
        String listJson = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isNotEmpty(listJson)) {
            return JSONUtil.toList(listJson, FarmCategory.class);
        }
        List<FarmCategory> farmCategoryList = query().orderByAsc("sort").list();
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(farmCategoryList));
        return farmCategoryList;
    }
}
