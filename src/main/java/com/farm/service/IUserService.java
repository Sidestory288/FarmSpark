package com.farm.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.farm.dto.LoginFormDTO;
import com.farm.dto.Result;
import com.farm.entity.User;

import javax.servlet.http.HttpSession;

public interface IUserService extends IService<User> {

    Result sendcode(String phone, HttpSession session);

    Result login(LoginFormDTO loginForm, HttpSession session);

    Result sign();

    Result signCount();
}
