package com.farm.service;

import com.farm.dto.Result;
import com.farm.entity.FarmPost;
import com.baomidou.mybatisplus.extension.service.IService;

public interface IFarmPostService extends IService<FarmPost> {

    Result queryFarmPostById(Long id);

    Result queryHotFarmPost(Integer current);

    Result likeFarmPost(Long id);

    Result queryFarmPostLikes(Long id);

    Result saveFarmPost(FarmPost farmPost);

    Result queryFarmPostOfFollow(Long max, Integer offset);
}
