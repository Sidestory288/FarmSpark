package com.farm.controller;


import com.farm.dto.Result;
import com.farm.service.IProductOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/product-order")
public class ProductOrderController {

    @Autowired
    private IProductOrderService productOrderService;

    @PostMapping("/seckill/{id}")
    public Result seckillProduct(@PathVariable("id") Long productId) {
        return productOrderService.seckillProduct(productId);
    }
}
