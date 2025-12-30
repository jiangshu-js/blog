package com.example.blog.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.blog.entity.Comment;
import com.example.blog.service.CommentService;
import com.example.blog.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;
    private final PermissionUtil permissionUtil; // 注入权限工具类

    /**
     * 发表评论（登录用户均可操作）
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createComment(
            @RequestParam Long articleId,
            @RequestParam String content,
            @RequestParam(required = false) Long parentId,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录再发表评论");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 2. 基础参数验证
        if (articleId == null || articleId <= 0) {
            result.put("success", false);
            result.put("message", "文章ID不能为空且必须大于0");
            return ResponseEntity.badRequest().body(result);
        }

        if (!StringUtils.hasText(content) || content.trim().length() < 2) {
            result.put("success", false);
            result.put("message", "评论内容至少2个字符");
            return ResponseEntity.badRequest().body(result);
        }

        // 父评论参数校验：若传递父评论ID，必须大于0
        Map<String, Object> commentData = new HashMap<>();
        commentData.put("articleId", articleId);
        commentData.put("content", content.trim());
        if (parentId != null) {
            if (parentId > 0) {
                commentData.put("parentId", parentId);
            } else {
                result.put("success", false);
                result.put("message", "父评论ID必须大于0");
                return ResponseEntity.badRequest().body(result);
            }
        }

        boolean success = commentService.createComment(commentData, session);

        if (success) {
            result.put("success", true);
            result.put("message", "评论发表成功");
        } else {
            result.put("success", false);
            result.put("message", "评论发表失败，可能是文章不存在");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 回复评论（登录用户均可操作）
     */
    @PostMapping("/{parentId}/reply")
    public ResponseEntity<Map<String, Object>> replyComment(
            @PathVariable Long parentId,
            @RequestParam String content,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录再回复评论");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        if (!StringUtils.hasText(content) || content.trim().length() < 2) {
            result.put("success", false);
            result.put("message", "回复内容至少2个字符");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> commentData = new HashMap<>();
        commentData.put("content", content.trim());

        boolean success = commentService.replyComment(parentId, commentData, session);

        if (success) {
            result.put("success", true);
            result.put("message", "回复成功");
        } else {
            result.put("success", false);
            result.put("message", "回复失败，可能是父评论不存在");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 删除评论（管理员可删除所有，普通用户仅可删除自身评论）
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteComment(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录再删除评论");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 2. 获取评论信息，校验权限
        Comment comment = commentService.getCommentDetail(id);
        if (comment == null) {
            result.put("success", false);
            result.put("message", "评论不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // 3. 校验：管理员或评论作者
        if (!permissionUtil.isOwnerOrAdmin(session, comment.getUserId())) {
            result.put("success", false);
            result.put("message", "无权限删除该评论");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        boolean success = commentService.deleteComment(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "评论删除成功");
        } else {
            result.put("success", false);
            result.put("message", "评论删除失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 审核评论（仅管理员可操作）
     */
    @PostMapping("/{id}/review")
    public ResponseEntity<Map<String, Object>> reviewComment(
            @PathVariable Long id,
            @RequestParam Integer status,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否为管理员
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限审核评论，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        if (status < 0 || status > 2) {
            result.put("success", false);
            result.put("message", "状态值无效，仅支持0（待审核）、1（已发布）、2（已删除）");
            return ResponseEntity.badRequest().body(result);
        }

        boolean success = commentService.reviewComment(id, status, session);

        if (success) {
            result.put("success", true);
            String[] statusText = {"待审核", "已发布", "已删除"};
            result.put("message", "评论状态已更新为：" + statusText[status]);
        } else {
            result.put("success", false);
            result.put("message", "审核失败，可能是评论不存在");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 批量校准评论点赞数（仅管理员可操作）
     */
    @PostMapping("/calibrate-like-count")
    public ResponseEntity<Map<String, Object>> batchCalibrateCommentLikeCount(HttpSession session) {
        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否为管理员
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限执行此操作，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        int affectedCount = commentService.batchCalibrateCommentLikeCount();

        result.put("success", true);
        result.put("message", "评论点赞数批量校准完成");
        result.put("affectedCommentCount", affectedCount);
        return ResponseEntity.ok(result);
    }

    // ------------------- 以下为公开/登录用户可查看接口 -------------------
    /**
     * 获取评论详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getCommentDetail(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        Comment comment = commentService.getCommentDetail(id);

        if (comment == null) {
            result.put("success", false);
            result.put("message", "评论不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        result.put("success", true);
        result.put("comment", comment);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取文章评论列表
     */
    @GetMapping("/article/{articleId}")
    public ResponseEntity<Map<String, Object>> getArticleComments(
            @PathVariable Long articleId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {

        Map<String, Object> result = new HashMap<>();
        Page<Comment> commentPage = commentService.getArticleComments(articleId, page, size);

        result.put("success", true);
        result.put("data", commentPage);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取评论回复列表
     */
    @GetMapping("/{parentId}/replies")
    public ResponseEntity<Map<String, Object>> getCommentReplies(@PathVariable Long parentId) {
        Map<String, Object> result = new HashMap<>();
        List<Comment> replies = commentService.getCommentReplies(parentId);

        result.put("success", true);
        result.put("replies", replies);
        return ResponseEntity.ok(result);
    }

    /**
     * 点赞评论（登录用户均可操作）
     */
    @PostMapping("/{id}/like")
    public ResponseEntity<Map<String, Object>> likeComment(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录再点赞评论");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        boolean success = commentService.likeComment(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "点赞成功");
        } else {
            result.put("success", false);
            result.put("message", "点赞失败，可能是评论不存在或已点赞");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 取消点赞评论（登录用户均可操作）
     */
    @PostMapping("/{id}/unlike")
    public ResponseEntity<Map<String, Object>> unlikeComment(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录再取消点赞");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        boolean success = commentService.unlikeComment(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "取消点赞成功");
        } else {
            result.put("success", false);
            result.put("message", "取消点赞失败，可能是评论不存在或未点赞");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 校验当前用户是否已给评论点赞
     */
    @GetMapping("/{id}/is-liked")
    public ResponseEntity<Map<String, Object>> checkCommentLiked(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();
        Long userId = permissionUtil.getCurrentUserId(session);

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            result.put("isLiked", false);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        boolean isLiked = commentService.checkUserCommentLiked(id, userId);
        result.put("success", true);
        result.put("isLiked", isLiked);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取评论真实点赞数
     */
    @GetMapping("/{id}/like-count")
    public ResponseEntity<Map<String, Object>> getCommentLikeCount(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        Integer realLikeCount = commentService.countRealCommentLikes(id);

        result.put("success", true);
        result.put("likeCount", realLikeCount);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取指定用户点赞过的评论列表（管理员可查看所有，普通用户仅可查看自身）
     */
    @GetMapping("/user/liked/{userId}")
    public ResponseEntity<Map<String, Object>> getUserLikedComments(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") Integer limit,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 权限校验：管理员或查看自身数据
        if (!permissionUtil.isOwnerOrAdmin(session, userId)) {
            result.put("success", false);
            result.put("message", "仅可查看自身的点赞评论记录");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        List<Comment> likedComments = commentService.getUserLikedComments(userId, limit);
        result.put("success", true);
        result.put("comments", likedComments);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取当前登录用户点赞过的评论列表
     */
    @GetMapping("/my/liked")
    public ResponseEntity<Map<String, Object>> getMyLikedComments(
            @RequestParam(defaultValue = "10") Integer limit,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();
        Long userId = permissionUtil.getCurrentUserId(session);

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        List<Comment> likedComments = commentService.getUserLikedComments(userId, limit);
        result.put("success", true);
        result.put("comments", likedComments);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取用户评论列表（管理员可查看所有，普通用户仅可查看自身）
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserComments(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 权限校验：管理员或查看自身数据
        if (!permissionUtil.isOwnerOrAdmin(session, userId)) {
            result.put("success", false);
            result.put("message", "仅可查看自身的评论记录");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        Page<Comment> commentPage = commentService.getUserComments(userId, page, size);
        result.put("success", true);
        result.put("data", commentPage);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取最新评论
     */
    @GetMapping("/latest")
    public ResponseEntity<Map<String, Object>> getLatestComments(
            @RequestParam(defaultValue = "10") Integer limit) {

        Map<String, Object> result = new HashMap<>();
        List<Comment> latestComments = commentService.getLatestComments(limit);

        result.put("success", true);
        result.put("comments", latestComments);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取评论统计信息
     */
    @GetMapping("/article/{articleId}/stats")
    public ResponseEntity<Map<String, Object>> getCommentStats(@PathVariable Long articleId) {
        Map<String, Object> result = new HashMap<>();
        Map<String, Object> stats = commentService.getCommentStats(articleId);

        result.put("success", true);
        result.put("stats", stats);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取我的评论
     */
    @GetMapping("/my")
    public ResponseEntity<Map<String, Object>> getMyComments(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();
        Long userId = permissionUtil.getCurrentUserId(session);

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        Page<Comment> commentPage = commentService.getUserComments(userId, page, size);
        result.put("success", true);
        result.put("data", commentPage);
        return ResponseEntity.ok(result);
    }
}