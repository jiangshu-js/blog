package com.example.blog.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();

        // 获取表名
        String tableName = getTableName(metaObject);

        // 公共字段
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);

        // User 表
        if ("user".equals(tableName)) {
            this.strictInsertFill(metaObject, "gender", String.class, "未知");
            this.strictInsertFill(metaObject, "role", String.class, "USER");
        }
        // Article 表
        else if ("article".equals(tableName)) {
            this.strictInsertFill(metaObject, "status", Integer.class, 0);
            this.strictInsertFill(metaObject, "viewCount", Integer.class, 0);
            this.strictInsertFill(metaObject, "likeCount", Integer.class, 0);
            this.strictInsertFill(metaObject, "commentCount", Integer.class, 0);
            this.strictInsertFill(metaObject, "isTop", Boolean.class, false);
            this.strictInsertFill(metaObject, "isRecommend", Boolean.class, false);
            this.strictInsertFill(metaObject, "publishTime", LocalDateTime.class, now);
        }
        // Category 表
        else if ("category".equals(tableName)) {
            this.strictInsertFill(metaObject, "parentId", Long.class, 0L);
            this.strictInsertFill(metaObject, "sortOrder", Integer.class, 0);
            this.strictInsertFill(metaObject, "articleCount", Integer.class, 0);
        }
        // Comment 表
        else if ("comment".equals(tableName)) {
            this.strictInsertFill(metaObject, "parentId", Long.class, 0L);
            this.strictInsertFill(metaObject, "status", Integer.class, 0);
            this.strictInsertFill(metaObject, "likeCount", Integer.class, 0);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, now);

        // 如果是文章从草稿变为发布状态，设置发布时间
        String tableName = getTableName(metaObject);
        if ("article".equals(tableName)) {
            Object status = metaObject.getValue("status");
            Object publishTime = metaObject.getValue("publishTime");
            if (status != null && (Integer) status == 1 && publishTime == null) {
                this.strictInsertFill(metaObject, "publishTime", LocalDateTime.class, now);
            }
        }
    }

    private String getTableName(MetaObject metaObject) {
        // 根据实体类路径判断表名
        String className = metaObject.getOriginalObject().getClass().getSimpleName();
        switch (className) {
            case "User": return "user";
            case "Article": return "article";
            case "Category": return "category";
            case "Comment": return "comment";
            default: return "";
        }
    }
}