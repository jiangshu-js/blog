package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.blog.entity.Article;
import com.example.blog.entity.ArticleLike;
import com.example.blog.mapper.ArticleLikeMapper;
import com.example.blog.mapper.ArticleMapper;
import com.example.blog.service.ArticleService;
import com.example.blog.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements ArticleService {

    private final ArticleMapper articleMapper;
    private final ArticleLikeMapper articleLikeMapper;
    private final PermissionUtil permissionUtil;

    @Override
    @Transactional
    public boolean createArticle(Map<String, Object> articleData, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                log.warn("用户未登录，无法创建文章");
                return false;
            }

            // 验证必填字段
            String title = (String) articleData.get("title");
            if (!StringUtils.hasText(title)) {
                log.warn("文章标题不能为空");
                return false;
            }

            // 创建文章对象
            Article article = Article.builder()
                    .title(title)
                    .userId(userId)
                    .status(0) // 默认草稿状态
                    .viewCount(0)
                    .likeCount(0)
                    .commentCount(0)
                    .isTop(false)
                    .isRecommend(false)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();

            // 设置可选字段
            if (articleData.containsKey("summary") && articleData.get("summary") != null) {
                article.setSummary((String) articleData.get("summary"));
            }

            if (articleData.containsKey("content") && articleData.get("content") != null) {
                article.setContent((String) articleData.get("content"));
            }

            if (articleData.containsKey("categoryId") && articleData.get("categoryId") != null) {
                try {
                    article.setCategoryId(Long.valueOf(articleData.get("categoryId").toString()));
                } catch (Exception e) {
                    log.warn("分类ID格式错误，使用默认值null");
                }
            }

            if (articleData.containsKey("status") && articleData.get("status") != null) {
                try {
                    Integer status = Integer.valueOf(articleData.get("status").toString());
                    // 如果要发布，内容不能为空
                    if (status == 1 && !StringUtils.hasText(article.getContent())) {
                        log.warn("发布状态下，文章内容不能为空");
                        return false;
                    }
                    article.setStatus(status);
                } catch (Exception e) {
                    log.warn("状态值格式错误，使用默认值0");
                }
            }

            boolean success = this.save(article);
            if (success) {
                log.info("文章创建成功，articleId: {}, title: {}", article.getId(), article.getTitle());
            } else {
                log.error("文章创建失败");
            }

            return success;
        } catch (Exception e) {
            log.error("创建文章失败", e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean updateArticle(Long id, Map<String, Object> articleData, HttpSession session) {
        try {
            Article article = this.getById(id);
            if (article == null) {
                log.warn("文章不存在，id: {}", id);
                return false;
            }

            // 更新字段
            boolean hasUpdate = false;

            if (articleData.containsKey("title") && articleData.get("title") != null) {
                String title = (String) articleData.get("title");
                if (StringUtils.hasText(title)) {
                    article.setTitle(title);
                    hasUpdate = true;
                }
            }

            if (articleData.containsKey("summary") && articleData.get("summary") != null) {
                article.setSummary((String) articleData.get("summary"));
                hasUpdate = true;
            }

            if (articleData.containsKey("content") && articleData.get("content") != null) {
                article.setContent((String) articleData.get("content"));
                hasUpdate = true;
            }

            if (articleData.containsKey("categoryId") && articleData.get("categoryId") != null) {
                try {
                    Long categoryId = Long.valueOf(articleData.get("categoryId").toString());
                    article.setCategoryId(categoryId);
                    hasUpdate = true;
                } catch (Exception e) {
                    log.warn("分类ID格式错误，跳过更新");
                }
            }

            if (articleData.containsKey("status") && articleData.get("status") != null) {
                try {
                    Integer status = Integer.valueOf(articleData.get("status").toString());
                    // 如果要发布，内容不能为空
                    if (status == 1 && !StringUtils.hasText(article.getContent())) {
                        log.warn("发布状态下，文章内容不能为空");
                        return false;
                    }
                    article.setStatus(status);
                    hasUpdate = true;
                } catch (Exception e) {
                    log.warn("状态值格式错误，跳过更新");
                }
            }

            if (hasUpdate) {
                article.setUpdateTime(LocalDateTime.now());
                boolean success = this.updateById(article);
                if (success) {
                    log.info("文章更新成功，articleId: {}", id);
                }
                return success;
            } else {
                log.info("没有需要更新的字段，articleId: {}", id);
                return true;
            }
        } catch (Exception e) {
            log.error("更新文章失败，文章ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean deleteArticle(Long id, HttpSession session) {
        try {
            Article article = this.getById(id);
            if (article == null) {
                log.warn("文章不存在，id: {}", id);
                return false;
            }

            // 先删除点赞记录
            LambdaQueryWrapper<ArticleLike> likeWrapper = new LambdaQueryWrapper<>();
            likeWrapper.eq(ArticleLike::getArticleId, id);
            int deletedLikeCount = articleLikeMapper.delete(likeWrapper);
            log.info("删除文章点赞记录，articleId: {}, deletedCount: {}", id, deletedLikeCount);

            // 删除文章
            boolean success = this.removeById(id);
            if (success) {
                log.info("文章删除成功，articleId: {}, title: {}", id, article.getTitle());
            } else {
                log.error("文章删除失败，articleId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("删除文章失败，文章ID: {}", id, e);
            return false;
        }
    }

    @Override
    public Article getArticleById(Long id) {
        try {
            Article article = this.getById(id);
            if (article == null) {
                log.debug("文章不存在，id: {}", id);
            }
            return article;
        } catch (Exception e) {
            log.error("获取文章失败，id: {}", id, e);
            return null;
        }
    }

    @Override
    public Article getArticleDetail(Long id, HttpSession session, boolean isAdmin) {
        try {
            Article article = articleMapper.selectArticleDetail(id);
            if (article == null) {
                log.debug("文章详情不存在，id: {}", id);
                return null;
            }

            // 检查权限：非管理员只能查看已发布文章
            if (!isAdmin && article.getStatus() != 1) {
                log.warn("无权限查看未发布文章，articleId: {}, status: {}", id, article.getStatus());
                return null;
            }

            // 增加浏览数（已发布文章或管理员查看时）
            if (isAdmin || article.getStatus() == 1) {
                int updated = articleMapper.incrementViewCount(id);
                if (updated > 0) {
                    article.setViewCount(article.getViewCount() + 1);
                    log.debug("增加文章浏览数，articleId: {}", id);
                }
            }

            return article;
        } catch (Exception e) {
            log.error("获取文章详情失败，id: {}", id, e);
            return null;
        }
    }

    @Override
    public Page<Article> getArticleList(Integer page, Integer size, Integer status,
                                        Long categoryId, String keyword) {
        try {
            Page<Article> pageParam = new Page<>(page, size);
            LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();

            if (status != null) {
                wrapper.eq(Article::getStatus, status);
            }

            if (categoryId != null && categoryId > 0) {
                wrapper.eq(Article::getCategoryId, categoryId);
            }

            if (StringUtils.hasText(keyword)) {
                wrapper.and(w -> w.like(Article::getTitle, keyword)
                        .or()
                        .like(Article::getSummary, keyword)
                        .or()
                        .like(Article::getContent, keyword));
            }

            wrapper.orderByDesc(Article::getIsTop)
                    .orderByDesc(Article::getCreateTime);

            Page<Article> result = this.page(pageParam, wrapper);
            log.debug("获取文章列表，page: {}, size: {}, total: {}, status: {}, categoryId: {}, keyword: {}",
                    page, size, result.getTotal(), status, categoryId, keyword);

            return result;
        } catch (Exception e) {
            log.error("获取文章列表失败，page: {}, size: {}, status: {}, categoryId: {}, keyword: {}",
                    page, size, status, categoryId, keyword, e);
            return new Page<>(page, size);
        }
    }

    @Override
    public Page<Article> getUserArticles(Long userId, Integer page, Integer size, Integer status) {
        try {
            Page<Article> pageParam = new Page<>(page, size);
            LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();

            wrapper.eq(Article::getUserId, userId);

            if (status != null) {
                wrapper.eq(Article::getStatus, status);
            }

            wrapper.orderByDesc(Article::getCreateTime);

            Page<Article> result = this.page(pageParam, wrapper);
            log.debug("获取用户文章列表，userId: {}, page: {}, size: {}, status: {}, total: {}",
                    userId, page, size, status, result.getTotal());

            return result;
        } catch (Exception e) {
            log.error("获取用户文章列表失败，userId: {}, page: {}, size: {}, status: {}",
                    userId, page, size, status, e);
            return new Page<>(page, size);
        }
    }

    @Override
    @Transactional
    public boolean publishArticle(Long id, HttpSession session) {
        try {
            Article article = this.getById(id);
            if (article == null) {
                log.warn("文章不存在，id: {}", id);
                return false;
            }

            // 检查文章内容是否为空
            if (!StringUtils.hasText(article.getContent())) {
                log.warn("文章内容不能为空，无法发布，articleId: {}", id);
                return false;
            }

            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, id)
                    .set(Article::getStatus, 1)
                    .set(Article::getUpdateTime, LocalDateTime.now());

            boolean success = this.update(updateWrapper);
            if (success) {
                log.info("文章发布成功，articleId: {}, title: {}", id, article.getTitle());
            } else {
                log.error("文章发布失败，articleId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("发布文章失败，文章ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean setArticleTop(Long id, Boolean isTop, HttpSession session) {
        try {
            Article article = this.getById(id);
            if (article == null) {
                log.warn("文章不存在，id: {}", id);
                return false;
            }

            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, id)
                    .set(Article::getIsTop, isTop)
                    .set(Article::getUpdateTime, LocalDateTime.now());

            boolean success = this.update(updateWrapper);
            if (success) {
                log.info("设置文章置顶成功，articleId: {}, isTop: {}", id, isTop);
            } else {
                log.error("设置文章置顶失败，articleId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("设置文章置顶失败，文章ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean setArticleRecommend(Long id, Boolean isRecommend, HttpSession session) {
        try {
            Article article = this.getById(id);
            if (article == null) {
                log.warn("文章不存在，id: {}", id);
                return false;
            }

            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, id)
                    .set(Article::getIsRecommend, isRecommend)
                    .set(Article::getUpdateTime, LocalDateTime.now());

            boolean success = this.update(updateWrapper);
            if (success) {
                log.info("设置文章推荐成功，articleId: {}, isRecommend: {}", id, isRecommend);
            } else {
                log.error("设置文章推荐失败，articleId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("设置文章推荐失败，文章ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean likeArticle(Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                log.warn("用户未登录，无法点赞文章");
                return false;
            }

            // 检查文章是否存在
            Article article = this.getById(id);
            if (article == null || article.getStatus() != 1) {
                log.warn("文章不存在或未发布，articleId: {}", id);
                return false;
            }

            // 检查是否已点赞
            LambdaQueryWrapper<ArticleLike> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ArticleLike::getArticleId, id)
                    .eq(ArticleLike::getUserId, userId);

            long likeCount = articleLikeMapper.selectCount(queryWrapper);
            if (likeCount > 0) {
                log.info("用户已点赞该文章，articleId: {}, userId: {}", id, userId);
                return false; // 已点赞
            }

            // 添加点赞记录 - 使用Builder模式创建实体
            ArticleLike articleLike = ArticleLike.builder()
                    .articleId(id)
                    .userId(userId)
                    .createTime(LocalDateTime.now())
                    .build();

            int insertResult = articleLikeMapper.insert(articleLike);
            if (insertResult <= 0) {
                log.error("插入文章点赞记录失败，articleId: {}, userId: {}", id, userId);
                return false;
            }

            // 更新文章点赞数
            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, id)
                    .setSql("like_count = like_count + 1");

            boolean updated = this.update(updateWrapper);
            if (updated) {
                log.info("点赞文章成功，articleId: {}, userId: {}", id, userId);
            } else {
                log.error("更新文章点赞数失败，articleId: {}", id);
            }

            return updated;
        } catch (Exception e) {
            log.error("点赞文章失败，文章ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean unlikeArticle(Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                log.warn("用户未登录，无法取消点赞");
                return false;
            }

            // 检查文章是否存在
            Article article = this.getById(id);
            if (article == null || article.getStatus() != 1) {
                log.warn("文章不存在或未发布，articleId: {}", id);
                return false;
            }

            // 删除点赞记录
            LambdaQueryWrapper<ArticleLike> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ArticleLike::getArticleId, id)
                    .eq(ArticleLike::getUserId, userId);

            int deleteCount = articleLikeMapper.delete(wrapper);
            if (deleteCount == 0) {
                log.info("用户未点赞该文章，无需取消，articleId: {}, userId: {}", id, userId);
                return false; // 未点赞
            }

            // 更新文章点赞数
            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, id)
                    .setSql("like_count = GREATEST(like_count - 1, 0)");

            boolean updated = this.update(updateWrapper);
            if (updated) {
                log.info("取消点赞文章成功，articleId: {}, userId: {}", id, userId);
            } else {
                log.error("更新文章点赞数失败，articleId: {}", id);
            }

            return updated;
        } catch (Exception e) {
            log.error("取消点赞文章失败，文章ID: {}", id, e);
            return false;
        }
    }

    @Override
    public boolean checkUserArticleLiked(Long articleId, Long userId) {
        try {
            LambdaQueryWrapper<ArticleLike> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ArticleLike::getArticleId, articleId)
                    .eq(ArticleLike::getUserId, userId);

            long count = articleLikeMapper.selectCount(wrapper);
            boolean liked = count > 0;
            log.debug("检查用户是否点赞文章，articleId: {}, userId: {}, liked: {}",
                    articleId, userId, liked);
            return liked;
        } catch (Exception e) {
            log.error("检查用户文章点赞状态失败，articleId: {}, userId: {}", articleId, userId, e);
            return false;
        }
    }

    @Override
    public Integer countRealArticleLikes(Long articleId) {
        try {
            LambdaQueryWrapper<ArticleLike> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ArticleLike::getArticleId, articleId);

            long count = articleLikeMapper.selectCount(wrapper);
            log.debug("统计文章真实点赞数，articleId: {}, count: {}", articleId, count);
            return Math.toIntExact(count);
        } catch (Exception e) {
            log.error("统计文章点赞数失败，articleId: {}", articleId, e);
            return 0;
        }
    }

    @Override
    public List<Article> getUserLikedArticles(Long userId, Integer limit) {
        try {
            if (limit == null || limit <= 0) {
                limit = 10; // 默认值
            }
            List<Article> articles = articleMapper.selectUserLikedArticles(userId, limit);
            log.debug("获取用户点赞的文章，userId: {}, limit: {}, 数量: {}",
                    userId, limit, articles.size());
            return articles;
        } catch (Exception e) {
            log.error("获取用户点赞文章列表失败，userId: {}, limit: {}", userId, limit, e);
            return List.of();
        }
    }

    @Override
    @Transactional
    public int batchCalibrateArticleLikeCount() {
        // 获取所有文章
        List<Article> articles = this.list();
        int affectedCount = 0;

        log.info("开始批量校准文章点赞数，总文章数: {}", articles.size());

        for (Article article : articles) {
            Long articleId = article.getId();
            Integer realLikeCount = countRealArticleLikes(articleId);
            Integer currentLikeCount = article.getLikeCount();

            // 处理空值情况
            if (currentLikeCount == null) {
                currentLikeCount = 0;
            }

            // 如果实际点赞数与记录数不一致，更新
            if (!realLikeCount.equals(currentLikeCount)) {
                article.setLikeCount(realLikeCount);
                boolean updated = this.updateById(article);
                if (updated) {
                    affectedCount++;
                    log.info("校准文章点赞数，articleId: {}, 标题: {}, 旧值: {}, 新值: {}",
                            articleId, article.getTitle(), currentLikeCount, realLikeCount);
                }
            }
        }

        log.info("批量校准完成，影响文章数: {}", affectedCount);
        return affectedCount;
    }

    @Override
    public List<Article> getHotArticles(Integer limit, Integer status) {
        try {
            if (limit == null || limit <= 0) {
                limit = 10; // 默认值
            }

            LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();

            if (status != null) {
                wrapper.eq(Article::getStatus, status);
            } else {
                wrapper.eq(Article::getStatus, 1); // 默认只获取已发布的
            }

            wrapper.orderByDesc(Article::getViewCount)
                    .orderByDesc(Article::getLikeCount)
                    .orderByDesc(Article::getCreateTime)
                    .last("LIMIT " + limit);

            List<Article> articles = this.list(wrapper);
            log.debug("获取热门文章，limit: {}, status: {}, 数量: {}", limit, status, articles.size());
            return articles;
        } catch (Exception e) {
            log.error("获取热门文章失败，limit: {}, status: {}", limit, status, e);
            return List.of();
        }
    }

    @Override
    public List<Article> getRecommendedArticles(Integer limit, Integer status) {
        try {
            if (limit == null || limit <= 0) {
                limit = 10; // 默认值
            }

            LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();

            if (status != null) {
                wrapper.eq(Article::getStatus, status);
            } else {
                wrapper.eq(Article::getStatus, 1); // 默认只获取已发布的
            }

            wrapper.eq(Article::getIsRecommend, true)
                    .orderByDesc(Article::getCreateTime)
                    .last("LIMIT " + limit);

            List<Article> articles = this.list(wrapper);
            log.debug("获取推荐文章，limit: {}, status: {}, 数量: {}", limit, status, articles.size());
            return articles;
        } catch (Exception e) {
            log.error("获取推荐文章失败，limit: {}, status: {}", limit, status, e);
            return List.of();
        }
    }

    @Override
    public Map<String, Object> getArticleStats(Long userId, boolean isAdmin) {
        Map<String, Object> stats = new HashMap<>();

        try {
            // 统计文章总数
            LambdaQueryWrapper<Article> totalWrapper = new LambdaQueryWrapper<>();
            if (!isAdmin) {
                totalWrapper.eq(Article::getUserId, userId);
            }
            long totalCount = this.count(totalWrapper);
            stats.put("totalCount", totalCount);

            // 统计已发布文章数
            LambdaQueryWrapper<Article> publishedWrapper = new LambdaQueryWrapper<>();
            if (!isAdmin) {
                publishedWrapper.eq(Article::getUserId, userId);
            }
            publishedWrapper.eq(Article::getStatus, 1);
            long publishedCount = this.count(publishedWrapper);
            stats.put("publishedCount", publishedCount);

            // 统计草稿数
            LambdaQueryWrapper<Article> draftWrapper = new LambdaQueryWrapper<>();
            if (!isAdmin) {
                draftWrapper.eq(Article::getUserId, userId);
            }
            draftWrapper.eq(Article::getStatus, 0);
            long draftCount = this.count(draftWrapper);
            stats.put("draftCount", draftCount);

            // 统计总浏览数
            long totalViews = 0;
            List<Article> articles = this.list(totalWrapper);
            for (Article article : articles) {
                totalViews += article.getViewCount() != null ? article.getViewCount() : 0;
            }
            stats.put("totalViews", totalViews);

            // 统计总点赞数
            long totalLikes = 0;
            for (Article article : articles) {
                totalLikes += article.getLikeCount() != null ? article.getLikeCount() : 0;
            }
            stats.put("totalLikes", totalLikes);

            // 统计总评论数
            long totalComments = 0;
            for (Article article : articles) {
                totalComments += article.getCommentCount() != null ? article.getCommentCount() : 0;
            }
            stats.put("totalComments", totalComments);

            // 统计置顶文章数
            LambdaQueryWrapper<Article> topWrapper = new LambdaQueryWrapper<>();
            if (!isAdmin) {
                topWrapper.eq(Article::getUserId, userId);
            }
            topWrapper.eq(Article::getIsTop, true);
            long topCount = this.count(topWrapper);
            stats.put("topCount", topCount);

            // 统计推荐文章数
            LambdaQueryWrapper<Article> recommendWrapper = new LambdaQueryWrapper<>();
            if (!isAdmin) {
                recommendWrapper.eq(Article::getUserId, userId);
            }
            recommendWrapper.eq(Article::getIsRecommend, true);
            long recommendCount = this.count(recommendWrapper);
            stats.put("recommendCount", recommendCount);

            // 统计平均浏览数
            if (publishedCount > 0) {
                double avgViews = (double) totalViews / publishedCount;
                stats.put("avgViews", Math.round(avgViews * 100.0) / 100.0);
            } else {
                stats.put("avgViews", 0);
            }

            // 统计平均点赞数
            if (publishedCount > 0) {
                double avgLikes = (double) totalLikes / publishedCount;
                stats.put("avgLikes", Math.round(avgLikes * 100.0) / 100.0);
            } else {
                stats.put("avgLikes", 0);
            }

            // 统计最新文章时间
            if (totalCount > 0) {
                LambdaQueryWrapper<Article> latestWrapper = new LambdaQueryWrapper<>();
                if (!isAdmin) {
                    latestWrapper.eq(Article::getUserId, userId);
                }
                latestWrapper.orderByDesc(Article::getCreateTime)
                        .last("LIMIT 1");
                Article latestArticle = this.getOne(latestWrapper);
                if (latestArticle != null) {
                    stats.put("latestArticleTime", latestArticle.getCreateTime());
                    stats.put("latestArticleTitle", latestArticle.getTitle());
                }
            }

            log.debug("获取文章统计信息，userId: {}, isAdmin: {}, stats: {}", userId, isAdmin, stats);

        } catch (Exception e) {
            log.error("获取文章统计信息失败，userId: {}, isAdmin: {}", userId, isAdmin, e);
            // 返回空统计信息
            stats.put("totalCount", 0);
            stats.put("publishedCount", 0);
            stats.put("draftCount", 0);
            stats.put("totalViews", 0);
            stats.put("totalLikes", 0);
            stats.put("totalComments", 0);
            stats.put("topCount", 0);
            stats.put("recommendCount", 0);
            stats.put("avgViews", 0);
            stats.put("avgLikes", 0);
        }

        return stats;
    }
}