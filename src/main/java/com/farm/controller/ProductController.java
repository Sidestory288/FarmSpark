package com.farm.controller;


import com.farm.dto.Result;
import com.farm.entity.Product;
import com.farm.service.IProductService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

import static com.farm.utils.RedisConstants.SECKILL_STOCK_KEY;


@RestController
@RequestMapping("/product")
public class ProductController {

    @Resource
    private IProductService productService;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 新增商品
     * @param product 商品信息
     * @return 商品id
     */
    @PostMapping
    public Result addProduct(@RequestBody Product product) {
        productService.save(product);
        return Result.ok(product.getId());
    }

    /**
     * 新增秒杀券
     * @param product 优惠券信息，包含秒杀信息
     * @return 优惠券id
     */
    @PostMapping("seckill")
    public Result addSeckillProduct(@RequestBody Product product) {
        productService.addSeckillProduct(product);
        Long productId = product.getId();
        stringRedisTemplate.opsForValue()
                .set(SECKILL_STOCK_KEY+productId,product.getStock().toString());
        return Result.ok(productId);
    }

    /**
     * 查询店铺的优惠券列表
     * @param farmId 店铺id
     * @return 优惠券列表
     */
    @GetMapping("/list/{farmId}")
    public Result queryProductOfFarm(@PathVariable("farmId") Long farmId) {
       return productService.queryProductOfFarm(farmId);
    }
}
