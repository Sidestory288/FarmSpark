package com.farm.service;

import com.farm.dto.Result;
import com.farm.entity.ProductOrder;
import com.baomidou.mybatisplus.extension.service.IService;

public interface IProductOrderService extends IService<ProductOrder> {

    Result seckillProduct(Long voucherId);

    void createProductOrder(ProductOrder productOrder);
}
