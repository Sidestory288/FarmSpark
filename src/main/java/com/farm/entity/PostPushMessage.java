package com.farm.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostPushMessage {
    private Long userId;
    private Long postId;
    private Long currentTime;
}
