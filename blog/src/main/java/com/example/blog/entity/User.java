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
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField(insertStrategy = FieldStrategy.NOT_EMPTY)
    private String username;

    @TableField(insertStrategy = FieldStrategy.NOT_EMPTY)
    private String password;

    @TableField(insertStrategy = FieldStrategy.IGNORED)
    private String email;

    @TableField(insertStrategy = FieldStrategy.IGNORED)
    private String avatar;

    @TableField(value = "gender", fill = FieldFill.INSERT)
    private String gender = "未知"; // 设置默认值

    @TableField(insertStrategy = FieldStrategy.IGNORED)
    private String signature;

    @TableField(value = "role", fill = FieldFill.INSERT)
    private String role = "USER"; // 设置默认值

    @TableField(fill = FieldFill.UPDATE)
    private LocalDateTime lastLoginTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}