package com.farm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.farm.dto.Result;
import com.farm.dto.ScrollResult;
import com.farm.dto.UserDTO;
import com.farm.entity.Farm;
import com.farm.entity.FarmPost;
import com.farm.entity.PostPushMessage;
import com.farm.entity.User;
import com.farm.mapper.FarmPostMapper;
import com.farm.service.IFarmPostService;
import com.farm.service.IFarmService;
import com.farm.service.IUserService;
import com.farm.utils.SystemConstants;
import com.farm.utils.UserHolder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.farm.utils.RedisConstants.POST_LIKED_KEY;
import static com.farm.utils.RedisConstants.FEED_KEY;

@Service
public class FarmPostServiceImpl extends ServiceImpl<FarmPostMapper, FarmPost> implements IFarmPostService {

    @Autowired
    private IUserService userService;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private IFarmService farmService;

    @Override
    public Result queryFarmPostById(Long id) {
        FarmPost farmPost = getById(id);
        if(farmPost == null) {
            return Result.fail("未查询到农场动态");
        }
        queryFarmPostUser(farmPost);
        isFarmPostLiked(farmPost);
        return Result.ok(farmPost);
    }

    private void isFarmPostLiked(FarmPost farmPost) {
        UserDTO userDTO = UserHolder.getUser();
        if(userDTO == null) {
            //没登陆，不用查
            farmPost.setIsLike(Boolean.FALSE);
            return;
        }
        Long userId = userDTO.getId();
        String key = POST_LIKED_KEY + farmPost.getId();
        Double score = stringRedisTemplate.opsForZSet().score(key, userId.toString());
        farmPost.setIsLike(score != null);
    }

    @Override
    public Result queryHotFarmPost(Integer current) {
        // 根据点赞数降序查询
        Page<FarmPost> page = query()
                .orderByDesc("liked")
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 获取当前页数据
        List<FarmPost> records = page.getRecords();
        // 完善用户信息和点赞状态
        records.forEach(farmPost -> {
            this.queryFarmPostUser(farmPost);
            this.isFarmPostLiked(farmPost);
        });
        return Result.ok(records);
    }

    @Override
    public Result likeFarmPost(Long id) {
        //获取登陆用户并判断是否点过赞
        Long userId = UserHolder.getUser().getId();
        String key = POST_LIKED_KEY + id;
        Double score = stringRedisTemplate.opsForZSet().score(key, userId.toString());

        //未点赞则可以点赞，数据库点赞数+1，并将用户存入set集合
        if(score == null) {
            boolean isSuccess = update().setSql("liked = liked + 1").eq("id", id).update();
            if(isSuccess) {
                stringRedisTemplate.opsForZSet().add(key, userId.toString(), System.currentTimeMillis());
            }
        } //点赞过则取消，数据库点赞数-1，将用户从set集合中移除
        else {
            boolean isSuccess = update().setSql("liked = liked - 1").eq("id", id).update();
            if(isSuccess) {
                stringRedisTemplate.opsForZSet().remove(key, userId.toString());
            }
        }
        return Result.ok();
    }

    @Override
    public Result queryFarmPostLikes(Long id) {
        String key = POST_LIKED_KEY + id;
        Set<String> top5 = stringRedisTemplate.opsForZSet().range(key, 0, 4);
        if(top5 == null || top5.isEmpty()) {
            return Result.ok(Collections.emptyList());
        }
        List<Long> ids = top5.stream()
                .map(Long::valueOf)
                .collect(Collectors.toList());
        String idStr = StrUtil.join(",", ids);

        //解析出用户的信息并返回
        List<UserDTO> userDTOS = userService.query()
                .in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list()
                .stream()
                .map(user -> BeanUtil.copyProperties(user, UserDTO.class))
                .collect(Collectors.toList());
        return Result.ok(userDTOS);
    }

    @Override
    public Result saveFarmPost(FarmPost farmPost) {
        UserDTO userDTO = UserHolder.getUser();
        Long userId = userDTO.getId();

        // 必须是农户才能发动态
        User user = userService.getById(userId);
        if (user == null || user.getRole() == null || user.getRole() != 1) {
            return Result.fail("无权限发布！只有认证农户可以发布农田动态。");
        }

        // 必须发在自己的农场名下
        Long targetFarmId = farmPost.getFarmId();
        if (targetFarmId == null) {
            return Result.fail("请指定归属农场！");
        }
        Farm targetFarm = farmService.getById(targetFarmId);
        if (targetFarm == null) {
            return Result.fail("指定的农场不存在！");
        }
        if (!userId.equals(targetFarm.getOwnerId())) {
            return Result.fail("越权操作！您只能为自己的农场发布动态。");
        }

        // 保存动态信息到数据库
        farmPost.setUserId(userId);
        boolean isSuccess = save(farmPost);
        if(!isSuccess) {
            return Result.fail("发布动态失败，请稍后重试！");
        }

        PostPushMessage message = new PostPushMessage(userId, farmPost.getId(), System.currentTimeMillis());
        rabbitTemplate.convertAndSend("post.topic", "post.push", message);

        return Result.ok(farmPost.getId());
    }

    @Override
    public Result queryFarmPostOfFollow(Long max, Integer offset) {
        UserDTO userDTO = UserHolder.getUser();
        String key = FEED_KEY + userDTO.getId();

        Set<ZSetOperations.TypedTuple<String>> typedTuples = stringRedisTemplate.opsForZSet()
                .reverseRangeByScoreWithScores(key, 0, max, offset, 2);
        if(typedTuples == null || typedTuples.isEmpty()) {
            return Result.ok();
        }

        List<Long> ids = new ArrayList<>(typedTuples.size());
        long minTime = 0;
        int os = offset;

        for(ZSetOperations.TypedTuple<String> typedTuple : typedTuples) {
            ids.add(Long.valueOf(typedTuple.getValue()));
            long time = typedTuple.getScore().longValue();
            if(time == minTime) {
                os++;
            } else {
                minTime = time;
                os = 1;
            }
        }

        String idStr = StrUtil.join(",", ids);
        List<FarmPost> farmPosts = query()
                .in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list();

        for(FarmPost farmPost : farmPosts) {
            queryFarmPostUser(farmPost);
            isFarmPostLiked(farmPost);
        }

        ScrollResult scrollResult = new ScrollResult();
        scrollResult.setList(farmPosts);
        scrollResult.setOffset(os);
        scrollResult.setMinTime(minTime);
        return Result.ok(scrollResult);
    }

    private void queryFarmPostUser(FarmPost farmPost) {
        Long userId = farmPost.getUserId();
        User user = userService.getById(userId);
        farmPost.setName(user.getNickName());
        farmPost.setIcon(user.getIcon());
    }
}