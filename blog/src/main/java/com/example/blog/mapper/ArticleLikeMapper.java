package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.ArticleLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ArticleLikeMapper extends BaseMapper<ArticleLike> {

    /**
     * 获取用户点赞过的文章列表
     */
    @Select("SELECT al.*, a.title as articleTitle, a.summary as articleSummary " +
            "FROM article_like al " +
            "INNER JOIN article a ON al.article_id = a.id " +
            "WHERE al.user_id = #{userId} AND a.status = 1 " +
            "ORDER BY al.create_time DESC " +
            "LIMIT #{limit}")
    List<ArticleLike> selectUserLikedArticles(@Param("userId") Long userId, @Param("limit") Integer limit);

    /**
     * 获取文章的最新点赞用户
     */
    @Select("SELECT al.*, u.username as userName, u.avatar as userAvatar " +
            "FROM article_like al " +
            "LEFT JOIN user u ON al.user_id = u.id " +
            "WHERE al.article_id = #{articleId} " +
            "ORDER BY al.create_time DESC " +
            "LIMIT #{limit}")
    List<ArticleLike> selectArticleRecentLikes(@Param("articleId") Long articleId, @Param("limit") Integer limit);

    /**
     * 检查用户是否点赞过文章
     */
    @Select("SELECT COUNT(*) FROM article_like " +
            "WHERE article_id = #{articleId} AND user_id = #{userId}")
    int checkUserLike(@Param("articleId") Long articleId, @Param("userId") Long userId);
}