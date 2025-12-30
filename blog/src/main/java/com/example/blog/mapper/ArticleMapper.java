package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Article;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 获取用户点赞过的文章列表
     */
    @Select("SELECT a.* FROM article a " +
            "INNER JOIN article_like al ON a.id = al.article_id " +
            "WHERE al.user_id = #{userId} AND a.status = 1 " +
            "ORDER BY al.create_time DESC " +
            "LIMIT #{limit}")
    List<Article> selectUserLikedArticles(@Param("userId") Long userId, @Param("limit") Integer limit);

    /**
     * 根据ID获取文章详情（带用户信息）
     */
    @Select("SELECT a.*, u.username as authorName, u.avatar as authorAvatar " +
            "FROM article a " +
            "LEFT JOIN user u ON a.user_id = u.id " +
            "WHERE a.id = #{id}")
    Article selectArticleDetail(@Param("id") Long id);

    /**
     * 增加文章浏览数
     */
    @Update("UPDATE article SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    /**
     * 获取热门文章（按点赞数和浏览数排序）
     */
    @Select("SELECT a.* FROM article a " +
            "WHERE a.status = 1 " +
            "ORDER BY (a.like_count * 0.6 + a.view_count * 0.4) DESC, a.create_time DESC " +
            "LIMIT #{limit}")
    List<Article> selectHotArticles(@Param("limit") Integer limit);

    /**
     * 获取推荐文章（管理员推荐）
     */
    @Select("SELECT a.* FROM article a " +
            "WHERE a.status = 1 AND a.is_recommend = true " +
            "ORDER BY a.create_time DESC " +
            "LIMIT #{limit}")
    List<Article> selectRecommendedArticles(@Param("limit") Integer limit);
}