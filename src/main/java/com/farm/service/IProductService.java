package com.farm.service;

import com.farm.dto.Result;
import com.farm.entity.Product;
import com.baomidou.mybatisplus.extension.service.IService;

public interface IProductService extends IService<Product> {

    void addSeckillProduct(Product product);

    Result queryProductOfFarm(Long farmId);
}
