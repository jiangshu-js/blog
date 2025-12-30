package com.example.blog.controller;

import com.example.blog.entity.Category;
import com.example.blog.service.CategoryService;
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
@RequestMapping("/api/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;
    private final PermissionUtil permissionUtil; // 注入权限工具类

    /**
     * 创建分类（仅管理员可操作）
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createCategory(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Long parentId,
            @RequestParam(required = false) Integer sortOrder,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否为管理员
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限创建分类，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        // 2. 参数验证
        if (!StringUtils.hasText(name)) {
            result.put("success", false);
            result.put("message", "分类名称不能为空");
            return ResponseEntity.badRequest().body(result);
        }

        Map<String, Object> categoryData = new HashMap<>();
        categoryData.put("name", name);
        if (StringUtils.hasText(description)) categoryData.put("description", description);
        if (parentId != null) categoryData.put("parentId", parentId);
        if (sortOrder != null) categoryData.put("sortOrder", sortOrder);

        boolean success = categoryService.createCategory(categoryData, session);

        if (success) {
            result.put("success", true);
            result.put("message", "分类创建成功");
        } else {
            result.put("success", false);
            result.put("message", "分类创建失败，可能是分类名已存在");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 更新分类（仅管理员可操作）
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateCategory(
            @PathVariable Long id,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Long parentId,
            @RequestParam(required = false) Integer sortOrder,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否为管理员
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限更新分类，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        Map<String, Object> categoryData = new HashMap<>();
        if (StringUtils.hasText(name)) categoryData.put("name", name);
        if (StringUtils.hasText(description)) categoryData.put("description", description);
        if (parentId != null) categoryData.put("parentId", parentId);
        if (sortOrder != null) categoryData.put("sortOrder", sortOrder);

        boolean success = categoryService.updateCategory(id, categoryData, session);

        if (success) {
            result.put("success", true);
            result.put("message", "分类更新成功");
        } else {
            result.put("success", false);
            result.put("message", "分类更新失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 删除分类（仅管理员可操作）
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteCategory(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否为管理员
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限删除分类，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        boolean success = categoryService.deleteCategory(id, session);

        if (success) {
            result.put("success", true);
            result.put("message", "分类删除成功");
        } else {
            result.put("success", false);
            result.put("message", "分类删除失败，可能该分类下存在文章或子分类");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 更新分类排序（仅管理员可操作）
     */
    @PutMapping("/{id}/order")
    public ResponseEntity<Map<String, Object>> updateCategoryOrder(
            @PathVariable Long id,
            @RequestParam Integer sortOrder,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 1. 校验是否为管理员
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限更新分类排序，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        boolean success = categoryService.updateCategoryOrder(id, sortOrder, session);

        if (success) {
            result.put("success", true);
            result.put("message", "分类排序更新成功");
        } else {
            result.put("success", false);
            result.put("message", "分类排序更新失败");
        }

        return ResponseEntity.ok(result);
    }

    // ------------------- 以下为公开接口，所有用户均可查看 -------------------
    /**
     * 获取分类详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getCategoryDetail(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        Category category = categoryService.getCategoryDetail(id);

        if (category == null) {
            result.put("success", false);
            result.put("message", "分类不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        result.put("success", true);
        result.put("category", category);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取所有分类列表
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllCategories() {
        Map<String, Object> result = new HashMap<>();
        List<Category> categories = categoryService.getAllCategories();

        result.put("success", true);
        result.put("categories", categories);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取分类树形结构
     */
    @GetMapping("/tree")
    public ResponseEntity<Map<String, Object>> getCategoryTree() {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> categoryTree = categoryService.getCategoryTree();

        result.put("success", true);
        result.put("tree", categoryTree);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取一级分类列表
     */
    @GetMapping("/root")
    public ResponseEntity<Map<String, Object>> getRootCategories() {
        Map<String, Object> result = new HashMap<>();
        List<Category> rootCategories = categoryService.getRootCategories();

        result.put("success", true);
        result.put("categories", rootCategories);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取子分类列表
     */
    @GetMapping("/{id}/children")
    public ResponseEntity<Map<String, Object>> getChildCategories(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        List<Category> childCategories = categoryService.getChildCategories(id);

        result.put("success", true);
        result.put("categories", childCategories);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取分类下的文章数量
     */
    @GetMapping("/{id}/article-count")
    public ResponseEntity<Map<String, Object>> getCategoryArticleCount(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        Integer articleCount = categoryService.getCategoryArticleCount(id);

        result.put("success", true);
        result.put("articleCount", articleCount);
        return ResponseEntity.ok(result);
    }
}