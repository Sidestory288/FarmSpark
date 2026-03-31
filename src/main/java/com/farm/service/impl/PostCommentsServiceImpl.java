package com.farm.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.farm.dto.Result;
import com.farm.dto.UserDTO;
import com.farm.entity.PostComments;
import com.farm.entity.User;
import com.farm.mapper.PostCommentsMapper;
import com.farm.service.IPostCommentsService;
import com.farm.service.IUserService;
import com.farm.utils.SystemConstants;
import com.farm.utils.UserHolder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PostCommentsServiceImpl extends ServiceImpl<PostCommentsMapper, PostComments> implements IPostCommentsService {

    @Resource
    private IUserService userService;

    @Override
    public Result saveComment(PostComments comment) {
        // 获取当前登录用户
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            return Result.fail("请先登录！");
        }

        // 补全评论基础信息
        comment.setUserId(user.getId());
        if (comment.getParentId() == null) {
            comment.setParentId(0L);
        }
        if (comment.getAnswerId() == null) {
            comment.setAnswerId(0L);
        }
        comment.setStatus(0);
        comment.setLiked(0);

        // 保存到数据库
        boolean success = save(comment);
        if (!success) {
            return Result.fail("评论发布失败");
        }
        // TODO 如果是二级评论(回复别人)，可以在这里通过 RabbitMQ 发送一条系统消息通知被回复的人
        return Result.ok(comment.getId());
    }

    @Override
    public Result queryCommentsByPostId(Long postId, Integer current) {
        // 先分页查询该动态下的所有一级评论
        Page<PostComments> page = query()
                .eq("post_id", postId)
                .eq("parent_id", 0)
                .orderByDesc("liked", "create_time") // 按点赞数和时间倒序
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));

        List<PostComments> rootComments = page.getRecords();
        if (CollUtil.isEmpty(rootComments)) {
            return Result.ok();
        }

        // 提取所有一级评论的 ID
        List<Long> rootIds = rootComments.stream().map(PostComments::getId).collect(Collectors.toList());

        // 一次性查出这些一级评论下的所有二级评论/回复
        List<PostComments> childComments = query()
                .in("parent_id", rootIds)
                .orderByAsc("create_time") // 子评论一般按时间正序排列
                .list();

        // 将子评论按 parentId 分组 (转化为 Map<父评论ID, List<子评论>>)
        Map<Long, List<PostComments>> childCommentsMap = childComments.stream()
                .collect(Collectors.groupingBy(PostComments::getParentId));

        // 组装数据并封装用户信息
        for (PostComments rootComment : rootComments) {
            // 封装一级评论的用户信息 (头像、昵称)
            fillUserInfo(rootComment);

            // 获取并绑定对应的子评论集合
            List<PostComments> children = childCommentsMap.get(rootComment.getId());
            if (CollUtil.isNotEmpty(children)) {
                for (PostComments child : children) {
                    // 封装子评论的用户信息
                    fillUserInfo(child);
                    // 如果该子评论是回复其他人的，查出被回复人的昵称
                    if (child.getAnswerId() != null && child.getAnswerId() > 0) {
                        PostComments targetComment = getById(child.getAnswerId());
                        if (targetComment != null) {
                            User targetUser = userService.getById(targetComment.getUserId());
                            child.setTargetUser(targetUser.getNickName());
                        }
                    }
                }
                rootComment.setChildren(children);
            }
        }

        return Result.ok(rootComments);
    }
    private void fillUserInfo(PostComments comment) {
        User user = userService.getById(comment.getUserId());
        if (user != null) {
            comment.setNickname(user.getNickName());
            comment.setIcon(user.getIcon());
        }
    }
}