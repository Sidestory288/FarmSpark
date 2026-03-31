package com.farm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.farm.dto.Result;
import com.farm.entity.Product;
import com.farm.mapper.ProductMapper;
import com.farm.entity.SeckillProduct;
import com.farm.service.ISeckillProductService;
import com.farm.service.IProductService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;


@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements IProductService {

    @Resource
    private ISeckillProductService seckillProductService;

    @Override
    public Result queryProductOfFarm(Long farmId) {
        // 查询商品信息
        List<Product> products = getBaseMapper().queryProductOfFarm(farmId);
        // 返回结果
        return Result.ok(products);
    }

    @Override
    @Transactional
    public void addSeckillProduct(Product product) {
        // 保存商品
        save(product);
        // 保存秒杀信息
        SeckillProduct seckillProduct = new SeckillProduct();
        seckillProduct.setProductId(product.getId());
        seckillProduct.setStock(product.getStock());
        seckillProduct.setBeginTime(product.getBeginTime());
        seckillProduct.setEndTime(product.getEndTime());
        seckillProductService.save(seckillProduct);
    }
}
