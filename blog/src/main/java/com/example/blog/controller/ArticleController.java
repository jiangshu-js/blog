package com.example.blog.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.blog.entity.Article;
import com.example.blog.service.ArticleService;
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
@RequestMapping("/api/article")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;
    private final PermissionUtil permissionUtil; // 添加权限工具

    /**
     * 创建文章
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createArticle(
            @RequestParam String title,
            @RequestParam(required = false) String summary,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") Integer status,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 检查是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 基础参数验证
        if (!StringUtils.hasText(title)) {
            result.put("success", false);
            result.put("message", "文章标题不能为空");
            return ResponseEntity.badRequest().body(result);
        }

        // 发布状态下，内容不能为空
        if (status == 1 && !StringUtils.hasText(content)) {
            result.put("success", false);
            result.put("message", "发布状态下，文章内容不能为空");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> articleData = new HashMap<>();
        articleData.put("title", title);
        if (StringUtils.hasText(summary)) articleData.put("summary", summary);
        if (StringUtils.hasText(content)) articleData.put("content", content);
        if (categoryId != null) articleData.put("categoryId", categoryId);
        articleData.put("status", status);

        boolean success = articleService.createArticle(articleData, session);

        if (success) {
            result.put("success", true);
            result.put("message", "文章创建成功");
        } else {
            result.put("success", false);
            result.put("message", "文章创建失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 更新文章 - 管理员可以修改任何文章，用户只能修改自己的
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateArticle(
            @PathVariable Long id,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String summary,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 检查是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 先获取文章，检查权限
        Article article = articleService.getArticleById(id);
        if (article == null) {
            result.put("success", false);
            result.put("message", "文章不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // 检查权限：管理员或文章作者
        if (!permissionUtil.isOwnerOrAdmin(session, article.getUserId())) {
            result.put("success", false);
            result.put("message", "无权限修改该文章");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        Map<String, Object> articleData = new HashMap<>();
        if (StringUtils.hasText(title)) articleData.put("title", title);
        if (StringUtils.hasText(summary)) articleData.put("summary", summary);
        if (StringUtils.hasText(content)) articleData.put("content", content);
        if (categoryId != null) articleData.put("categoryId", categoryId);
        if (status != null) articleData.put("status", status);

        boolean success = articleService.updateArticle(id, articleData, session);

        if (success) {
            result.put("success", true);
            result.put("message", "文章更新成功");
        } else {
            result.put("success", false);
            result.put("message", "文章更新失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 删除文章 - 管理员可以删除任何文章，用户只能删除自己的
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteArticle(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 检查是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 先获取文章，检查权限
        Article article = articleService.getArticleById(id);
        if (article == null) {
            result.put("success", false);
            result.put("message", "文章不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // 检查权限：管理员或文章作者
        if (!permissionUtil.isOwnerOrAdmin(session, article.getUserId())) {
            result.put("success", false);
            result.put("message", "无权限删除该文章");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        boolean success = articleService.deleteArticle(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "文章删除成功");
        } else {
            result.put("success", false);
            result.put("message", "文章删除失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 获取文章详情 - 管理员可查看所有状态，用户只能查看已发布的
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getArticleDetail(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 判断是否是管理员
        boolean isAdmin = permissionUtil.isAdmin(session);

        Article article = articleService.getArticleDetail(id, session, isAdmin);

        if (article == null) {
            result.put("success", false);
            result.put("message", "文章不存在或无权限查看");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // 如果用户不是管理员且文章不是已发布状态，拒绝访问
        if (!isAdmin && article.getStatus() != 1) {
            result.put("success", false);
            result.put("message", "文章不存在或无权限查看");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        result.put("success", true);
        result.put("article", article);
        result.put("isAdmin", isAdmin); // 返回是否是管理员
        return ResponseEntity.ok(result);
    }

    /**
     * 获取文章列表 - 管理员可查看所有，普通用户只能查看已发布的
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getArticleList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            HttpSession session) { // 添加session参数

        Map<String, Object> result = new HashMap<>();

        // 判断是否是管理员
        boolean isAdmin = permissionUtil.isAdmin(session);
        Integer status = isAdmin ? null : 1; // 管理员查看所有状态，普通用户只看已发布

        Page<Article> articlePage = articleService.getArticleList(page, size, status, categoryId, keyword);

        result.put("success", true);
        result.put("data", articlePage);
        result.put("isAdmin", isAdmin);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取用户文章列表 - 管理员可查看所有用户文章，普通用户只能查看已发布的
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserArticles(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpSession session) { // 添加session参数

        Map<String, Object> result = new HashMap<>();

        // 判断是否是管理员
        boolean isAdmin = permissionUtil.isAdmin(session);
        Long currentUserId = permissionUtil.getCurrentUserId(session);

        // 如果不是管理员且不是查看自己的文章，只能查看已发布的
        Integer status = null;
        if (!isAdmin && (currentUserId == null || !currentUserId.equals(userId))) {
            status = 1; // 只能查看已发布的
        }

        Page<Article> articlePage = articleService.getUserArticles(userId, page, size, status);

        result.put("success", true);
        result.put("data", articlePage);
        result.put("isAdmin", isAdmin);
        return ResponseEntity.ok(result);
    }

    /**
     * 发布文章 - 管理员可以发布任何文章，用户只能发布自己的
     */
    @PostMapping("/{id}/publish")
    public ResponseEntity<Map<String, Object>> publishArticle(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 检查是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 先获取文章，检查权限
        Article article = articleService.getArticleById(id);
        if (article == null) {
            result.put("success", false);
            result.put("message", "文章不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // 检查权限：管理员或文章作者
        if (!permissionUtil.isOwnerOrAdmin(session, article.getUserId())) {
            result.put("success", false);
            result.put("message", "无权限发布该文章");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        boolean success = articleService.publishArticle(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "文章发布成功");
        } else {
            result.put("success", false);
            result.put("message", "文章发布失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 设置文章置顶 - 只有管理员可以操作
     */
    @PostMapping("/{id}/top")
    public ResponseEntity<Map<String, Object>> setArticleTop(
            @PathVariable Long id,
            @RequestParam Boolean isTop,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 只有管理员可以置顶文章
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "只有管理员可以设置文章置顶");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        boolean success = articleService.setArticleTop(id, isTop, session);

        if (success) {
            result.put("success", true);
            result.put("message", isTop ? "文章已置顶" : "文章已取消置顶");
        } else {
            result.put("success", false);
            result.put("message", "操作失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 设置文章推荐 - 只有管理员可以操作
     */
    @PostMapping("/{id}/recommend")
    public ResponseEntity<Map<String, Object>> setArticleRecommend(
            @PathVariable Long id,
            @RequestParam Boolean isRecommend,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 只有管理员可以推荐文章
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "只有管理员可以设置文章推荐");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        boolean success = articleService.setArticleRecommend(id, isRecommend, session);

        if (success) {
            result.put("success", true);
            result.put("message", isRecommend ? "文章已推荐" : "文章已取消推荐");
        } else {
            result.put("success", false);
            result.put("message", "操作失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 点赞文章
     */
    @PostMapping("/{id}/like")
    public ResponseEntity<Map<String, Object>> likeArticle(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 检查是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        boolean success = articleService.likeArticle(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "点赞成功");
        } else {
            result.put("success", false);
            result.put("message", "点赞失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 取消点赞文章
     */
    @PostMapping("/{id}/unlike")
    public ResponseEntity<Map<String, Object>> unlikeArticle(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 检查是否登录
        if (!permissionUtil.isLoggedIn(session)) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        boolean success = articleService.unlikeArticle(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "取消点赞成功");
        } else {
            result.put("success", false);
            result.put("message", "取消点赞失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 校验当前用户是否已给文章点赞
     */
    @GetMapping("/{id}/is-liked")
    public ResponseEntity<Map<String, Object>> checkArticleLiked(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();
        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            result.put("isLiked", false);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        boolean isLiked = articleService.checkUserArticleLiked(id, userId);
        result.put("success", true);
        result.put("isLiked", isLiked);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取文章真实点赞数（从 article_like 表统计）
     */
    @GetMapping("/{id}/like-count")
    public ResponseEntity<Map<String, Object>> getArticleLikeCount(
            @PathVariable Long id) {

        Map<String, Object> result = new HashMap<>();
        Integer realLikeCount = articleService.countRealArticleLikes(id);

        result.put("success", true);
        result.put("likeCount", realLikeCount);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取用户点赞过的文章列表 - 管理员可查看任何用户的，用户只能查看自己的
     */
    @GetMapping("/user/liked/{userId}")
    public ResponseEntity<Map<String, Object>> getUserLikedArticles(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") Integer limit,
            HttpSession session) { // 添加session参数

        Map<String, Object> result = new HashMap<>();

        Long currentUserId = permissionUtil.getCurrentUserId(session);
        boolean isAdmin = permissionUtil.isAdmin(session);

        // 检查权限：管理员或查看自己的点赞
        if (!isAdmin && (currentUserId == null || !currentUserId.equals(userId))) {
            result.put("success", false);
            result.put("message", "只能查看自己的点赞记录");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        List<Article> likedArticles = articleService.getUserLikedArticles(userId, limit);

        result.put("success", true);
        result.put("articles", likedArticles);
        result.put("isAdmin", isAdmin);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取当前登录用户点赞过的文章列表
     */
    @GetMapping("/my/liked")
    public ResponseEntity<Map<String, Object>> getMyLikedArticles(
            @RequestParam(defaultValue = "10") Integer limit,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();
        Long userId = (Long) session.getAttribute("userId");

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        List<Article> likedArticles = articleService.getUserLikedArticles(userId, limit);
        result.put("success", true);
        result.put("articles", likedArticles);
        return ResponseEntity.ok(result);
    }

    /**
     * 批量校准文章点赞数（管理员接口）- 添加管理员权限检查
     */
    @PostMapping("/calibrate-like-count")
    public ResponseEntity<Map<String, Object>> batchCalibrateArticleLikeCount(HttpSession session) {
        Map<String, Object> result = new HashMap<>();

        // 只有管理员可以执行校准操作
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限执行此操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        int affectedCount = articleService.batchCalibrateArticleLikeCount();

        result.put("success", true);
        result.put("message", "批量校准完成");
        result.put("affectedArticleCount", affectedCount);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取热门文章
     */
    @GetMapping("/hot")
    public ResponseEntity<Map<String, Object>> getHotArticles(
            @RequestParam(defaultValue = "10") Integer limit,
            HttpSession session) { // 添加session参数

        Map<String, Object> result = new HashMap<>();

        // 判断是否是管理员
        boolean isAdmin = permissionUtil.isAdmin(session);
        Integer status = isAdmin ? null : 1; // 管理员查看所有状态，普通用户只看已发布

        List<Article> hotArticles = articleService.getHotArticles(limit, status);

        result.put("success", true);
        result.put("articles", hotArticles);
        result.put("isAdmin", isAdmin);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取推荐文章
     */
    @GetMapping("/recommended")
    public ResponseEntity<Map<String, Object>> getRecommendedArticles(
            @RequestParam(defaultValue = "10") Integer limit,
            HttpSession session) { // 添加session参数

        Map<String, Object> result = new HashMap<>();

        // 判断是否是管理员
        boolean isAdmin = permissionUtil.isAdmin(session);
        Integer status = isAdmin ? null : 1; // 管理员查看所有状态，普通用户只看已发布

        List<Article> recommendedArticles = articleService.getRecommendedArticles(limit, status);

        result.put("success", true);
        result.put("articles", recommendedArticles);
        result.put("isAdmin", isAdmin);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取文章统计信息 - 管理员可查看所有统计，用户只能查看自己的
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getArticleStats(HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        Long userId = permissionUtil.getCurrentUserId(session);
        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        boolean isAdmin = permissionUtil.isAdmin(session);
        Map<String, Object> stats = articleService.getArticleStats(userId, isAdmin);

        if (stats == null) {
            result.put("success", false);
            result.put("message", "获取统计信息失败");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
        }

        result.put("success", true);
        result.put("stats", stats);
        result.put("isAdmin", isAdmin);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取我的文章列表（需要登录）
     */
    @GetMapping("/my")
    public ResponseEntity<Map<String, Object>> getMyArticles(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 管理员查看所有状态，普通用户查看所有自己的文章
        boolean isAdmin = permissionUtil.isAdmin(session);
        Integer status = isAdmin ? null : null; // 查看自己的所有文章

        Page<Article> articlePage = articleService.getUserArticles(userId, page, size, status);

        result.put("success", true);
        result.put("data", articlePage);
        result.put("isAdmin", isAdmin);
        return ResponseEntity.ok(result);
    }

    /**
     * 管理员获取所有文章（包含未发布的）- 仅管理员可用
     */
    @GetMapping("/admin/all")
    public ResponseEntity<Map<String, Object>> getAllArticlesForAdmin(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 只有管理员可以访问
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限访问");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        Page<Article> articlePage = articleService.getArticleList(page, size, null, categoryId, keyword);

        result.put("success", true);
        result.put("data", articlePage);
        return ResponseEntity.ok(result);
    }
}