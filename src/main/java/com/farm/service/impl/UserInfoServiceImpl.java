package com.farm.service.impl;

import com.farm.entity.UserInfo;
import com.farm.mapper.UserInfoMapper;
import com.farm.service.IUserInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class UserInfoServiceImpl extends ServiceImpl<UserInfoMapper, UserInfo> implements IUserInfoService {

}
