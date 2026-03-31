package com.farm.service;

import com.farm.entity.FarmCategory;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface IFarmCategoryService extends IService<FarmCategory> {

    List<FarmCategory> queryList();
}
