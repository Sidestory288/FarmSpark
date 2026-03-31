package com.farm.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.farm.dto.Result;
import com.farm.dto.UserDTO;
import com.farm.entity.FarmPost;
import com.farm.service.IFarmPostService;
import com.farm.utils.SystemConstants;
import com.farm.utils.UserHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/post")
public class FarmPostController {

    @Resource
    private IFarmPostService farmPostService;

    @GetMapping("/{id}")
    public Result queryFarmPostById(@PathVariable("id") Long id) {
        return farmPostService.queryFarmPostById(id);
    }

    @PostMapping
    public Result saveFarmPost(@RequestBody FarmPost farmPost) {
        return farmPostService.saveFarmPost(farmPost);
    }

    @PutMapping("/like/{id}")
    public Result likeFarmPost(@PathVariable("id") Long id) {
        return farmPostService.likeFarmPost(id);
    }

    @GetMapping("/of/me")
    public Result queryMyFarmPost(@RequestParam(value = "current", defaultValue = "1") Integer current) {
        // 获取登录用户
        UserDTO user = UserHolder.getUser();
        // 根据用户查询
        Page<FarmPost> page = farmPostService.query()
                .eq("user_id", user.getId()).page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 获取当前页数据
        List<FarmPost> records = page.getRecords();
        return Result.ok(records);
    }

    @GetMapping("/hot")
    public Result queryHotFarmPost(@RequestParam(value = "current", defaultValue = "1") Integer current) {
        return farmPostService.queryHotFarmPost(current);
    }

    @GetMapping("/likes/{id}")
    public Result queryFarmPostLikes(@PathVariable("id") Long id) {
        return farmPostService.queryFarmPostLikes(id);
    }

    @GetMapping("/of/user")
    public Result queryFarmPostByUserId(
            @RequestParam(value = "current", defaultValue = "1") Integer current,
            @RequestParam("id") Long id) {
        // 根据用户查询
        Page<FarmPost> page = farmPostService.query()
                .eq("user_id", id).page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 获取当前页数据
        List<FarmPost> records = page.getRecords();
        return Result.ok(records);
    }

    @GetMapping("/of/follow")
    public Result queryFarmPostOfFollow(@RequestParam("lastId") Long max, @RequestParam(value = "offset",defaultValue = "0") Integer offset) {
        return farmPostService.queryFarmPostOfFollow(max,offset);
    }
}
