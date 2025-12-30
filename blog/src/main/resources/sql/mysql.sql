-- 用户表
CREATE TABLE `user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(255) NOT NULL COMMENT '密码',
  `email` varchar(100) COMMENT '邮箱',
  `avatar` varchar(255) COMMENT '头像URL',
  `gender` tinyint(1) DEFAULT 0 COMMENT '性别(0:未知,1:男,2:女)',
  `signature` varchar(500) DEFAULT '' COMMENT '个性签名',
  `role` tinyint(1) DEFAULT 0 COMMENT '角色(0:博主,1:管理员)',
  `last_login_time` datetime COMMENT '最后登录时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 文章表
CREATE TABLE `article` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '文章ID',
  `user_id` bigint(20) NOT NULL COMMENT '作者ID',
  `title` varchar(200) NOT NULL COMMENT '文章标题',
  `summary` varchar(500) COMMENT '文章摘要',
  `content` longtext COMMENT '文章内容',
  `category_id` bigint(20) COMMENT '分类ID',
  `status` tinyint(1) DEFAULT 0 COMMENT '状态(0:草稿,1:已发布,2:私密)',
  `view_count` int(11) DEFAULT 0 COMMENT '浏览数',
  `like_count` int(11) DEFAULT 0 COMMENT '点赞数',
  `comment_count` int(11) DEFAULT 0 COMMENT '评论数',
  `is_top` tinyint(1) DEFAULT 0 COMMENT '是否置顶',
  `is_recommend` tinyint(1) DEFAULT 0 COMMENT '是否推荐',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `publish_time` datetime COMMENT '发布时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_category_id` (`category_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章表';

-- 分类表
CREATE TABLE `category` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` varchar(50) NOT NULL COMMENT '分类名称',
  `description` varchar(200) COMMENT '分类描述',
  `parent_id` bigint(20) DEFAULT 0 COMMENT '父级分类ID',
  `sort_order` int(11) DEFAULT 0 COMMENT '排序',
  `article_count` int(11) DEFAULT 0 COMMENT '文章数量',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类表';

-- 评论表
CREATE TABLE `comment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '评论ID',
  `article_id` bigint(20) NOT NULL COMMENT '文章ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID(已登录用户，非空)',
  `parent_id` bigint(20) DEFAULT 0 COMMENT '父评论ID（0表示一级评论）',
  `content` text NOT NULL COMMENT '评论内容',
  `status` tinyint(1) DEFAULT 0 COMMENT '状态(0:待审核,1:已发布,2:已删除)',
  `like_count` int(11) DEFAULT 0 COMMENT '点赞数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_article_id` (`article_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 文章点赞表
CREATE TABLE `article_like` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '点赞ID（主键）',
  `article_id` bigint(20) NOT NULL COMMENT '文章ID（关联article表id）',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID（关联user表id）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_article_user` (`article_id`,`user_id`) COMMENT '唯一约束，避免同一用户重复点赞同一文章',
  KEY `idx_article_id` (`article_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章点赞表';

-- 评论点赞表
CREATE TABLE `comment_like` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '点赞ID（主键）',
  `comment_id` bigint(20) NOT NULL COMMENT '评论ID（关联comment表id）',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID（关联user表id）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_comment_user` (`comment_id`,`user_id`) COMMENT '唯一约束，避免同一用户重复点赞同一评论',
  KEY `idx_comment_id` (`comment_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞表';

-- 插入初始分类数据
INSERT INTO `category` (name, description, parent_id, sort_order) VALUES
('技术分享', '分享各种技术知识和经验', 0, 1),
('Java开发', 'Java相关技术分享', 1, 1),
('前端开发', 'HTML、CSS、JavaScript等前端技术', 1, 2),
('数据库', 'MySQL、Redis等数据库技术', 1, 3),
('生活随笔', '记录生活点滴和感悟', 0, 2),
('旅行见闻', '旅行中的所见所闻', 5, 1),
('读书笔记', '读书心得和笔记', 5, 2),
('学习笔记', '整理学习过程中的笔记', 0, 3),
('项目经验', '分享项目开发经验', 0, 4);

-- 插入测试文章数据
INSERT INTO `article` (user_id, title, summary, content, category_id, status, view_count, like_count, comment_count, publish_time) VALUES
(1, 'Spring Boot 入门教程', '本文介绍Spring Boot的基本使用', 'Spring Boot是一个快速开发框架...', 2, 1, 100, 20, 5, NOW()),
(1, 'Vue.js 实战指南', 'Vue.js前端框架的使用技巧', 'Vue.js是一套渐进式JavaScript框架...', 3, 1, 80, 15, 3, NOW()),
(2, 'MySQL优化技巧', '提高MySQL数据库性能的方法', '索引优化、查询优化...', 4, 1, 120, 30, 8, NOW()),
(1, 'Java多线程编程', 'Java并发编程的基本概念', '线程创建、同步机制...', 2, 1, 90, 25, 6, NOW());

-- 插入测试评论数据
INSERT INTO `comment` (article_id, user_id, content, status, like_count) VALUES
(1, 2, '这篇文章写得很好，对我帮助很大！', 1, 5),
(1, 1, '感谢支持，后续会更新更多内容', 1, 2),
(2, 2, 'Vue3的Composition API用起来怎么样？', 1, 3),
(3, 1, 'MySQL的索引优化部分讲得很详细', 1, 4);