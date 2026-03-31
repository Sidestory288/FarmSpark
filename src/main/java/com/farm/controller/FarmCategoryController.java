package com.farm.controller;


import com.farm.dto.Result;
import com.farm.service.IFarmCategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("/farm-category")
public class FarmCategoryController {
    @Resource
    private IFarmCategoryService farmCategoryService;

    @GetMapping("/list")
    public Result queryCategoryList() {
        return Result.ok(farmCategoryService.queryList());
    }
}
