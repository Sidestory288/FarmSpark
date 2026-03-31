package com.farm.controller;

import com.farm.dto.Result;
import com.farm.entity.PostComments;
import com.farm.service.IPostCommentsService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/comments")
public class PostCommentsController {

    @Resource
    private IPostCommentsService commentsService;

    /**
     * 发布一条评论或回复
     */
    @PostMapping
    public Result saveComment(@RequestBody PostComments comment) {
        return commentsService.saveComment(comment);
    }

    /**
     * 分页查询某条助农动态下的评论树
     * @param postId 动态ID
     * @param current 当前页码
     */
    @GetMapping("/of/post")
    public Result queryCommentsByPostId(
            @RequestParam("postId") Long postId,
            @RequestParam(value = "current", defaultValue = "1") Integer current) {
        return commentsService.queryCommentsByPostId(postId, current);
    }
}
