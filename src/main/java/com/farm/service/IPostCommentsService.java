package com.farm.service;

import com.farm.dto.Result;
import com.farm.entity.PostComments;
import com.baomidou.mybatisplus.extension.service.IService;

public interface IPostCommentsService extends IService<PostComments> {

    Result saveComment(PostComments comment);

    Result queryCommentsByPostId(Long postId, Integer current);
}
