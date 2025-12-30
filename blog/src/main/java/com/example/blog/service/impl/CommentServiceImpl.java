package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.blog.entity.Comment;
import com.example.blog.entity.CommentLike;
import com.example.blog.entity.Article;
import com.example.blog.mapper.CommentLikeMapper;
import com.example.blog.mapper.CommentMapper;
import com.example.blog.mapper.ArticleMapper;
import com.example.blog.service.CommentService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;
    private final ArticleMapper articleMapper;

    @Override
    @Transactional
    public boolean createComment(Map<String, Object> commentData, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                log.warn("用户未登录，无法创建评论");
                return false;
            }

            Long articleId;
            try {
                articleId = Long.valueOf(commentData.get("articleId").toString());
            } catch (Exception e) {
                log.error("文章ID格式错误: {}", commentData.get("articleId"));
                return false;
            }

            // 检查文章是否存在
            Article article = articleMapper.selectById(articleId);
            if (article == null) {
                log.warn("文章不存在，articleId: {}", articleId);
                return false;
            }

            String content = (String) commentData.get("content");
            if (content == null || content.trim().length() < 2) {
                log.warn("评论内容过短");
                return false;
            }

            Comment comment = Comment.builder()
                    .articleId(articleId)
                    .userId(userId)
                    .content(content.trim())
                    .status(1) // 默认已发布，可根据需要改为0（待审核）
                    .likeCount(0)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();

            // 处理父评论ID
            if (commentData.containsKey("parentId") && commentData.get("parentId") != null) {
                try {
                    Long parentId = Long.valueOf(commentData.get("parentId").toString());
                    if (parentId > 0) {
                        Comment parentComment = this.getById(parentId);
                        if (parentComment != null && parentComment.getArticleId().equals(articleId)) {
                            comment.setParentId(parentId);
                        } else {
                            log.warn("父评论不存在或不属于同一文章，parentId: {}", parentId);
                            comment.setParentId(0L);
                        }
                    } else {
                        comment.setParentId(0L);
                    }
                } catch (Exception e) {
                    log.error("父评论ID格式错误，设置为顶级评论", e);
                    comment.setParentId(0L);
                }
            } else {
                comment.setParentId(0L); // 默认设为顶级评论
            }

            boolean success = this.save(comment);

            // 更新文章评论数
            if (success) {
                LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(Article::getId, articleId)
                        .setSql("comment_count = comment_count + 1");
                articleMapper.update(null, updateWrapper);
                log.info("评论创建成功，articleId: {}, commentId: {}", articleId, comment.getId());
            } else {
                log.error("评论保存失败");
            }

            return success;
        } catch (Exception e) {
            log.error("创建评论失败", e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean replyComment(Long parentId, Map<String, Object> commentData, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                log.warn("用户未登录，无法回复评论");
                return false;
            }

            // 检查父评论是否存在
            Comment parentComment = this.getById(parentId);
            if (parentComment == null || parentComment.getStatus() != 1) {
                log.warn("父评论不存在或未发布，parentId: {}", parentId);
                return false;
            }

            String content = (String) commentData.get("content");
            if (content == null || content.trim().length() < 2) {
                log.warn("回复内容过短");
                return false;
            }

            Comment comment = Comment.builder()
                    .articleId(parentComment.getArticleId())
                    .userId(userId)
                    .parentId(parentId)
                    .content(content.trim())
                    .status(1) // 默认已发布
                    .likeCount(0)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();

            boolean success = this.save(comment);

            // 更新文章评论数
            if (success) {
                LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(Article::getId, parentComment.getArticleId())
                        .setSql("comment_count = comment_count + 1");
                articleMapper.update(null, updateWrapper);
                log.info("回复评论成功，parentId: {}, commentId: {}", parentId, comment.getId());
            } else {
                log.error("回复评论保存失败");
            }

            return success;
        } catch (Exception e) {
            log.error("回复评论失败，父评论ID: {}", parentId, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean deleteComment(Long id, HttpSession session) {
        try {
            Comment comment = this.getById(id);
            if (comment == null) {
                log.warn("评论不存在，id: {}", id);
                return false;
            }

            Long articleId = comment.getArticleId();
            Long parentId = comment.getParentId();

            // 先删除点赞记录
            LambdaQueryWrapper<CommentLike> likeWrapper = new LambdaQueryWrapper<>();
            likeWrapper.eq(CommentLike::getCommentId, id);
            int deletedLikeCount = commentLikeMapper.delete(likeWrapper);
            log.info("删除评论点赞记录，commentId: {}, deletedCount: {}", id, deletedLikeCount);

            // 检查是否有子评论（回复）
            LambdaQueryWrapper<Comment> childWrapper = new LambdaQueryWrapper<>();
            childWrapper.eq(Comment::getParentId, id);

            long childCount = this.count(childWrapper);
            log.info("评论子评论数量，commentId: {}, childCount: {}", id, childCount);

            boolean success;
            if (childCount > 0) {
                // 有子评论，逻辑删除
                comment.setStatus(2); // 已删除状态
                comment.setContent("该评论已删除");
                comment.setUpdateTime(LocalDateTime.now());
                success = this.updateById(comment);
                log.info("逻辑删除评论（有子评论），commentId: {}", id);
            } else {
                // 无子评论，物理删除
                success = this.removeById(id);
                log.info("物理删除评论，commentId: {}, success: {}", id, success);

                // 如果是顶级评论，还需要删除其下的所有回复
                if (success && parentId != null && parentId == 0) {
                    LambdaQueryWrapper<Comment> repliesWrapper = new LambdaQueryWrapper<>();
                    repliesWrapper.eq(Comment::getParentId, id);
                    int deletedRepliesCount = commentLikeMapper.delete(likeWrapper);
                    log.info("删除顶级评论的回复，commentId: {}, deletedRepliesCount: {}", id, deletedRepliesCount);
                }
            }

            // 更新文章评论数（减少1个）
            if (success) {
                LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(Article::getId, articleId)
                        .setSql("comment_count = GREATEST(comment_count - 1, 0)");
                articleMapper.update(null, updateWrapper);
                log.info("更新文章评论数，articleId: {}, commentId: {}", articleId, id);
            }

            return success;
        } catch (Exception e) {
            log.error("删除评论失败，评论ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean reviewComment(Long id, Integer status, HttpSession session) {
        try {
            Comment comment = this.getById(id);
            if (comment == null) {
                log.warn("评论不存在，id: {}", id);
                return false;
            }

            if (status < 0 || status > 2) {
                log.warn("评论状态值无效: {}", status);
                return false;
            }

            comment.setStatus(status);
            comment.setUpdateTime(LocalDateTime.now());

            boolean success = this.updateById(comment);
            log.info("审核评论，commentId: {}, status: {}, success: {}", id, status, success);
            return success;
        } catch (Exception e) {
            log.error("审核评论失败，评论ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public int batchCalibrateCommentLikeCount() {
        // 获取所有评论
        List<Comment> comments = this.list();
        int affectedCount = 0;

        log.info("开始批量校准评论点赞数，总评论数: {}", comments.size());

        for (Comment comment : comments) {
            Long commentId = comment.getId();
            Integer realLikeCount = countRealCommentLikes(commentId);
            Integer currentLikeCount = comment.getLikeCount();

            // 处理空值情况
            if (currentLikeCount == null) {
                currentLikeCount = 0;
            }

            // 如果实际点赞数与记录数不一致，更新
            if (!realLikeCount.equals(currentLikeCount)) {
                comment.setLikeCount(realLikeCount);
                boolean updated = this.updateById(comment);
                if (updated) {
                    affectedCount++;
                    log.info("校准评论点赞数，commentId: {}, 旧值: {}, 新值: {}",
                            commentId, currentLikeCount, realLikeCount);
                }
            }
        }

        log.info("批量校准完成，影响评论数: {}", affectedCount);
        return affectedCount;
    }

    @Override
    public Comment getCommentDetail(Long id) {
        try {
            Comment comment = commentMapper.selectCommentDetail(id);
            if (comment == null) {
                log.debug("评论详情不存在，id: {}", id);
            }
            return comment;
        } catch (Exception e) {
            log.error("获取评论详情失败，id: {}", id, e);
            return null;
        }
    }

    @Override
    public Page<Comment> getArticleComments(Long articleId, Integer page, Integer size) {
        Page<Comment> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(Comment::getArticleId, articleId)
                .eq(Comment::getStatus, 1) // 只获取已发布的评论
                .eq(Comment::getParentId, 0) // 只获取顶级评论（parentId=0）
                .orderByDesc(Comment::getCreateTime);

        return this.page(pageParam, wrapper);
    }

    @Override
    public List<Comment> getCommentReplies(Long parentId) {
        try {
            LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();

            wrapper.eq(Comment::getParentId, parentId)
                    .eq(Comment::getStatus, 1) // 只获取已发布的回复
                    .orderByAsc(Comment::getCreateTime);

            List<Comment> replies = this.list(wrapper);
            log.debug("获取评论回复，parentId: {}, 回复数量: {}", parentId, replies.size());
            return replies;
        } catch (Exception e) {
            log.error("获取评论回复失败，parentId: {}", parentId, e);
            return List.of();
        }
    }

    @Override
    @Transactional
    public boolean likeComment(Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                log.warn("用户未登录，无法点赞评论");
                return false;
            }

            // 检查评论是否存在
            Comment comment = this.getById(id);
            if (comment == null || comment.getStatus() != 1) {
                log.warn("评论不存在或未发布，commentId: {}", id);
                return false;
            }

            // 检查是否已点赞
            LambdaQueryWrapper<CommentLike> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(CommentLike::getCommentId, id)
                    .eq(CommentLike::getUserId, userId);

            long likeCount = commentLikeMapper.selectCount(queryWrapper);
            if (likeCount > 0) {
                log.info("用户已点赞该评论，commentId: {}, userId: {}", id, userId);
                return false; // 已点赞
            }

            // 添加点赞记录 - 使用Builder模式创建实体
            CommentLike commentLike = CommentLike.builder()
                    .commentId(id)
                    .userId(userId)
                    .createTime(LocalDateTime.now())
                    .build();

            int insertResult = commentLikeMapper.insert(commentLike);
            if (insertResult <= 0) {
                log.error("插入点赞记录失败，commentId: {}, userId: {}", id, userId);
                return false;
            }

            // 更新评论点赞数
            LambdaUpdateWrapper<Comment> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Comment::getId, id)
                    .setSql("like_count = like_count + 1");

            boolean updated = this.update(updateWrapper);
            if (updated) {
                log.info("点赞评论成功，commentId: {}, userId: {}", id, userId);
            } else {
                log.error("更新评论点赞数失败，commentId: {}", id);
            }

            return updated;
        } catch (Exception e) {
            log.error("点赞评论失败，评论ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean unlikeComment(Long id, HttpSession session) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                log.warn("用户未登录，无法取消点赞");
                return false;
            }

            // 检查评论是否存在
            Comment comment = this.getById(id);
            if (comment == null || comment.getStatus() != 1) {
                log.warn("评论不存在或未发布，commentId: {}", id);
                return false;
            }

            // 删除点赞记录
            LambdaQueryWrapper<CommentLike> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(CommentLike::getCommentId, id)
                    .eq(CommentLike::getUserId, userId);

            int deleteCount = commentLikeMapper.delete(wrapper);
            if (deleteCount == 0) {
                log.info("用户未点赞该评论，无需取消，commentId: {}, userId: {}", id, userId);
                return false; // 未点赞
            }

            // 更新评论点赞数
            LambdaUpdateWrapper<Comment> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Comment::getId, id)
                    .setSql("like_count = GREATEST(like_count - 1, 0)");

            boolean updated = this.update(updateWrapper);
            if (updated) {
                log.info("取消点赞评论成功，commentId: {}, userId: {}", id, userId);
            } else {
                log.error("更新评论点赞数失败，commentId: {}", id);
            }

            return updated;
        } catch (Exception e) {
            log.error("取消点赞评论失败，评论ID: {}", id, e);
            return false;
        }
    }

    @Override
    public boolean checkUserCommentLiked(Long commentId, Long userId) {
        try {
            LambdaQueryWrapper<CommentLike> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(CommentLike::getCommentId, commentId)
                    .eq(CommentLike::getUserId, userId);

            long count = commentLikeMapper.selectCount(wrapper);
            boolean liked = count > 0;
            log.debug("检查用户是否点赞评论，commentId: {}, userId: {}, liked: {}",
                    commentId, userId, liked);
            return liked;
        } catch (Exception e) {
            log.error("检查用户点赞状态失败，commentId: {}, userId: {}", commentId, userId, e);
            return false;
        }
    }

    @Override
    public Integer countRealCommentLikes(Long commentId) {
        try {
            LambdaQueryWrapper<CommentLike> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(CommentLike::getCommentId, commentId);

            long count = commentLikeMapper.selectCount(wrapper);
            log.debug("统计评论真实点赞数，commentId: {}, count: {}", commentId, count);
            return Math.toIntExact(count);
        } catch (Exception e) {
            log.error("统计评论点赞数失败，commentId: {}", commentId, e);
            return 0;
        }
    }

    @Override
    public List<Comment> getUserLikedComments(Long userId, Integer limit) {
        try {
            if (limit == null || limit <= 0) {
                limit = 10; // 默认值
            }
            List<Comment> comments = commentMapper.selectUserLikedComments(userId, limit);
            log.debug("获取用户点赞的评论，userId: {}, limit: {}, 数量: {}",
                    userId, limit, comments.size());
            return comments;
        } catch (Exception e) {
            log.error("获取用户点赞评论列表失败，userId: {}, limit: {}", userId, limit, e);
            return List.of();
        }
    }

    @Override
    public Page<Comment> getUserComments(Long userId, Integer page, Integer size) {
        try {
            Page<Comment> pageParam = new Page<>(page, size);
            LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();

            wrapper.eq(Comment::getUserId, userId)
                    .eq(Comment::getStatus, 1) // 只获取已发布的评论
                    .orderByDesc(Comment::getCreateTime);

            Page<Comment> result = this.page(pageParam, wrapper);
            log.debug("获取用户评论列表，userId: {}, page: {}, size: {}, total: {}",
                    userId, page, size, result.getTotal());
            return result;
        } catch (Exception e) {
            log.error("获取用户评论列表失败，userId: {}, page: {}, size: {}", userId, page, size, e);
            return new Page<>(page, size);
        }
    }

    @Override
    public List<Comment> getLatestComments(Integer limit) {
        try {
            if (limit == null || limit <= 0) {
                limit = 10; // 默认值
            }

            LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Comment::getStatus, 1) // 只获取已发布的评论
                    .orderByDesc(Comment::getCreateTime)
                    .last("LIMIT " + limit);

            List<Comment> comments = this.list(wrapper);
            log.debug("获取最新评论，limit: {}, 数量: {}", limit, comments.size());
            return comments;
        } catch (Exception e) {
            log.error("获取最新评论失败，limit: {}", limit, e);
            return List.of();
        }
    }

    @Override
    public Map<String, Object> getCommentStats(Long articleId) {
        Map<String, Object> stats = new HashMap<>();

        try {
            // 统计已发布评论总数
            LambdaQueryWrapper<Comment> publishedWrapper = new LambdaQueryWrapper<>();
            publishedWrapper.eq(Comment::getArticleId, articleId)
                    .eq(Comment::getStatus, 1);
            long publishedCount = this.count(publishedWrapper);
            stats.put("publishedCount", publishedCount);

            // 统计顶级评论数（parentId = 0）
            LambdaQueryWrapper<Comment> topLevelWrapper = new LambdaQueryWrapper<>();
            topLevelWrapper.eq(Comment::getArticleId, articleId)
                    .eq(Comment::getStatus, 1)
                    .eq(Comment::getParentId, 0);
            long topLevelCount = this.count(topLevelWrapper);
            stats.put("topLevelCount", topLevelCount);

            // 统计回复数
            stats.put("replyCount", publishedCount - topLevelCount);

            // 统计总点赞数
            long totalLikes = 0;
            List<Comment> comments = this.list(publishedWrapper);
            for (Comment comment : comments) {
                totalLikes += comment.getLikeCount() != null ? comment.getLikeCount() : 0;
            }
            stats.put("totalLikes", totalLikes);

            // 统计最新评论时间
            if (publishedCount > 0) {
                LambdaQueryWrapper<Comment> latestWrapper = new LambdaQueryWrapper<>();
                latestWrapper.eq(Comment::getArticleId, articleId)
                        .eq(Comment::getStatus, 1)
                        .orderByDesc(Comment::getCreateTime)
                        .last("LIMIT 1");
                Comment latestComment = this.getOne(latestWrapper);
                if (latestComment != null) {
                    stats.put("latestCommentTime", latestComment.getCreateTime());
                    stats.put("latestCommentContent", latestComment.getContent());
                }
            }

            // 统计待审核评论数
            LambdaQueryWrapper<Comment> pendingWrapper = new LambdaQueryWrapper<>();
            pendingWrapper.eq(Comment::getArticleId, articleId)
                    .eq(Comment::getStatus, 0);
            long pendingCount = this.count(pendingWrapper);
            stats.put("pendingCount", pendingCount);

            // 统计已删除评论数
            LambdaQueryWrapper<Comment> deletedWrapper = new LambdaQueryWrapper<>();
            deletedWrapper.eq(Comment::getArticleId, articleId)
                    .eq(Comment::getStatus, 2);
            long deletedCount = this.count(deletedWrapper);
            stats.put("deletedCount", deletedCount);

            // 统计总评论数（所有状态）
            LambdaQueryWrapper<Comment> totalWrapper = new LambdaQueryWrapper<>();
            totalWrapper.eq(Comment::getArticleId, articleId);
            long totalCount = this.count(totalWrapper);
            stats.put("totalCount", totalCount);

            log.debug("获取评论统计信息，articleId: {}, stats: {}", articleId, stats);

        } catch (Exception e) {
            log.error("获取评论统计信息失败，articleId: {}", articleId, e);
            // 返回空统计信息
            stats.put("publishedCount", 0);
            stats.put("topLevelCount", 0);
            stats.put("replyCount", 0);
            stats.put("totalLikes", 0);
            stats.put("pendingCount", 0);
            stats.put("deletedCount", 0);
            stats.put("totalCount", 0);
        }

        return stats;
    }
}