package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 获取评论详情（带用户信息）
     */
    @Select("SELECT c.*, u.username as authorName, u.avatar as authorAvatar " +
            "FROM comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "WHERE c.id = #{id}")
    Comment selectCommentDetail(@Param("id") Long id);

    /**
     * 获取用户点赞过的评论列表
     */
    @Select("SELECT c.*, u.username as authorName, u.avatar as authorAvatar " +
            "FROM comment c " +
            "INNER JOIN comment_like cl ON c.id = cl.comment_id " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "WHERE cl.user_id = #{userId} AND c.status = 1 " +
            "ORDER BY cl.create_time DESC " +
            "LIMIT #{limit}")
    List<Comment> selectUserLikedComments(@Param("userId") Long userId, @Param("limit") Integer limit);

    /**
     * 获取文章评论树（包含回复）
     */
    @Select("SELECT c.*, u.username as authorName, u.avatar as authorAvatar, " +
            "pu.username as replyToName " +
            "FROM comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "LEFT JOIN comment pc ON c.parent_id = pc.id " +
            "LEFT JOIN user pu ON pc.user_id = pu.id " +
            "WHERE c.article_id = #{articleId} AND c.status = 1 " +
            "ORDER BY c.create_time ASC")
    List<Comment> selectArticleCommentTree(@Param("articleId") Long articleId);

    /**
     * 获取评论及其父评论信息
     */
    @Select("SELECT c.*, u.username as authorName, u.avatar as authorAvatar, " +
            "p.user_id as parentUserId, pu.username as parentUserName " +
            "FROM comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "LEFT JOIN comment p ON c.parent_id = p.id " +
            "LEFT JOIN user pu ON p.user_id = pu.id " +
            "WHERE c.id = #{id}")
    Comment selectCommentWithParentInfo(@Param("id") Long id);
}