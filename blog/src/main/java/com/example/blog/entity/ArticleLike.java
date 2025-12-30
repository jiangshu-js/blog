package com.example.blog.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 文章点赞
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("article_like")
public class ArticleLike {

    /**
     * 点赞ID（主键，自增）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 文章ID（关联article表id，插入时非空）
     */
    @TableField(insertStrategy = FieldStrategy.NOT_EMPTY)
    private Long articleId;

    /**
     * 用户ID（关联user表id，插入时非空）
     */
    @TableField(insertStrategy = FieldStrategy.NOT_EMPTY)
    private Long userId;

    /**
     * 点赞时间（插入时自动填充）
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}