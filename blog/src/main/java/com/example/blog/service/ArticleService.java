package com.example.blog.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.blog.entity.Article;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Map;

public interface ArticleService {

    /**
     * 创建文章
     */
    boolean createArticle(Map<String, Object> articleData, HttpSession session);

    /**
     * 更新文章
     */
    boolean updateArticle(Long id, Map<String, Object> articleData, HttpSession session);

    /**
     * 删除文章
     */
    boolean deleteArticle(Long id, HttpSession session);

    /**
     * 根据ID获取文章（基础信息）
     */
    Article getArticleById(Long id);

    /**
     * 获取文章详情（带关联信息）
     */
    Article getArticleDetail(Long id, HttpSession session, boolean isAdmin);

    /**
     * 获取文章列表
     */
    Page<Article> getArticleList(Integer page, Integer size, Integer status,
                                 Long categoryId, String keyword);

    /**
     * 获取用户文章列表
     */
    Page<Article> getUserArticles(Long userId, Integer page, Integer size, Integer status);

    /**
     * 发布文章
     */
    boolean publishArticle(Long id, HttpSession session);

    /**
     * 设置文章置顶
     */
    boolean setArticleTop(Long id, Boolean isTop, HttpSession session);

    /**
     * 设置文章推荐
     */
    boolean setArticleRecommend(Long id, Boolean isRecommend, HttpSession session);

    /**
     * 点赞文章
     */
    boolean likeArticle(Long id, HttpSession session);

    /**
     * 取消点赞文章
     */
    boolean unlikeArticle(Long id, HttpSession session);

    /**
     * 检查用户是否点赞文章
     */
    boolean checkUserArticleLiked(Long articleId, Long userId);

    /**
     * 统计文章真实点赞数
     */
    Integer countRealArticleLikes(Long articleId);

    /**
     * 获取用户点赞过的文章列表
     */
    List<Article> getUserLikedArticles(Long userId, Integer limit);

    /**
     * 批量校准文章点赞数
     */
    int batchCalibrateArticleLikeCount();

    /**
     * 获取热门文章
     */
    List<Article> getHotArticles(Integer limit, Integer status);

    /**
     * 获取推荐文章
     */
    List<Article> getRecommendedArticles(Integer limit, Integer status);

    /**
     * 获取文章统计信息
     */
    Map<String, Object> getArticleStats(Long userId, boolean isAdmin);
}