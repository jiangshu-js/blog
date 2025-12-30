package com.example.blog.service;

import com.example.blog.entity.Category;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Map;

public interface CategoryService {

    /**
     * 创建分类
     */
    boolean createCategory(Map<String, Object> categoryData, HttpSession session);

    /**
     * 更新分类
     */
    boolean updateCategory(Long id, Map<String, Object> categoryData, HttpSession session);

    /**
     * 删除分类
     */
    boolean deleteCategory(Long id, HttpSession session);

    /**
     * 更新分类排序
     */
    boolean updateCategoryOrder(Long id, Integer sortOrder, HttpSession session);

    /**
     * 获取分类详情
     */
    Category getCategoryDetail(Long id);

    /**
     * 获取所有分类列表
     */
    List<Category> getAllCategories();

    /**
     * 获取分类树形结构
     */
    List<Map<String, Object>> getCategoryTree();

    /**
     * 获取一级分类列表
     */
    List<Category> getRootCategories();

    /**
     * 获取子分类列表
     */
    List<Category> getChildCategories(Long parentId);

    /**
     * 获取分类下的文章数量
     */
    Integer getCategoryArticleCount(Long id);
}