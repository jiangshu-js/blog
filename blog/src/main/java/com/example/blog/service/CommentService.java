package com.example.blog.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.blog.entity.Comment;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Map;

public interface CommentService {

    /**
     * 创建评论
     */
    boolean createComment(Map<String, Object> commentData, HttpSession session);

    /**
     * 回复评论
     */
    boolean replyComment(Long parentId, Map<String, Object> commentData, HttpSession session);

    /**
     * 删除评论
     */
    boolean deleteComment(Long id, HttpSession session);

    /**
     * 审核评论
     */
    boolean reviewComment(Long id, Integer status, HttpSession session);

    /**
     * 批量校准评论点赞数
     */
    int batchCalibrateCommentLikeCount();

    /**
     * 获取评论详情
     */
    Comment getCommentDetail(Long id);

    /**
     * 获取文章评论列表
     */
    Page<Comment> getArticleComments(Long articleId, Integer page, Integer size);

    /**
     * 获取评论回复列表
     */
    List<Comment> getCommentReplies(Long parentId);

    /**
     * 点赞评论
     */
    boolean likeComment(Long id, HttpSession session);

    /**
     * 取消点赞评论
     */
    boolean unlikeComment(Long id, HttpSession session);

    /**
     * 检查用户是否点赞评论
     */
    boolean checkUserCommentLiked(Long commentId, Long userId);

    /**
     * 统计评论真实点赞数
     */
    Integer countRealCommentLikes(Long commentId);

    /**
     * 获取用户点赞过的评论列表
     */
    List<Comment> getUserLikedComments(Long userId, Integer limit);

    /**
     * 获取用户评论列表
     */
    Page<Comment> getUserComments(Long userId, Integer page, Integer size);

    /**
     * 获取最新评论
     */
    List<Comment> getLatestComments(Integer limit);

    /**
     * 获取评论统计信息
     */
    Map<String, Object> getCommentStats(Long articleId);
}