package com.farm.service;

import com.farm.dto.Result;
import com.farm.entity.Farm;
import com.baomidou.mybatisplus.extension.service.IService;

public interface IFarmService extends IService<Farm> {

    Result queryById(Long id);

    Result update(Farm shop);

    Result saveFarm(Farm farm);
}
