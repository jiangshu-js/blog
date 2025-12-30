package com.example.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("article")
public class Article {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField(insertStrategy = FieldStrategy.NOT_EMPTY)
    private String title;

    @TableField(insertStrategy = FieldStrategy.IGNORED)
    private String summary;

    @TableField(insertStrategy = FieldStrategy.IGNORED)
    private String content;

    @TableField("category_id")
    private Long categoryId;

    @TableField(value = "status", fill = FieldFill.INSERT)
    private Integer status = 0; // 0:草稿,1:已发布,2:私密

    @TableField("view_count")
    private Integer viewCount = 0;

    @TableField("like_count")
    private Integer likeCount = 0;

    @TableField("comment_count")
    private Integer commentCount = 0;

    @TableField("is_top")
    private Boolean isTop = false;

    @TableField("is_recommend")
    private Boolean isRecommend = false;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime publishTime;
}