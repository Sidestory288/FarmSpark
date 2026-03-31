package com.farm.controller;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farm.dto.Result;
import com.farm.entity.Farm;
import com.farm.service.IFarmService;
import com.farm.utils.SystemConstants;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/farm")
public class FarmController {

    @Resource
    public IFarmService farmService;

    /**
     * 根据id查询商铺信息
     * @param id 商铺id
     * @return 商铺详情数据
     */
    @GetMapping("/{id}")
    public Result queryFarmById(@PathVariable Long id) {
        return farmService.queryById(id);
    }

    /**
     * 新增商铺信息
     * @param farm 商铺数据
     * @return 商铺id
     */
    @PostMapping
    public Result saveFarm(@RequestBody Farm farm) {
        return farmService.saveFarm(farm);
    }

    /**
     * 更新商铺信息
     * @param farm 商铺数据
     * @return 无
     */
    @PutMapping
    public Result updateFarm(@RequestBody Farm farm) {
        // 写入数据库
        return farmService.update(farm);
    }

    /**
     * 根据商铺类型分页查询商铺信息
     * @param categoryId 商铺类型
     * @param current 页码
     * @return 商铺列表
     */
    @GetMapping("/of/category")
    public Result queryFarmByCategory(
            @RequestParam("categoryId") Integer categoryId,
            @RequestParam(value = "current", defaultValue = "1") Integer current
    ) {
        // 根据类型分页查询
        Page<Farm> page = farmService.query()
                .eq("category_id", categoryId)
                .page(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE));
        // 返回数据
        return Result.ok(page.getRecords());
    }

    /**
     * 根据商铺名称关键字分页查询商铺信息
     * @param name 商铺名称关键字
     * @param current 页码
     * @return 商铺列表
     */
    @GetMapping("/of/name")
    public Result queryFarmByName(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "current", defaultValue = "1") Integer current
    ) {
        // 根据类型分页查询
        Page<Farm> page = farmService.query()
                .like(StrUtil.isNotBlank(name), "name", name)
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 返回数据
        return Result.ok(page.getRecords());
    }
}
