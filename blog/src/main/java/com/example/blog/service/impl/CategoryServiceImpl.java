package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.blog.entity.Article;
import com.example.blog.entity.Category;
import com.example.blog.mapper.ArticleMapper;
import com.example.blog.mapper.CategoryMapper;
import com.example.blog.service.CategoryService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final ArticleMapper articleMapper;

    @Override
    @Transactional
    public boolean createCategory(Map<String, Object> categoryData, HttpSession session) {
        try {
            // 验证分类名称是否已存在
            String name = (String) categoryData.get("name");
            if (!StringUtils.hasText(name)) {
                log.warn("分类名称不能为空");
                return false;
            }

            LambdaQueryWrapper<Category> nameWrapper = new LambdaQueryWrapper<>();
            nameWrapper.eq(Category::getName, name.trim());
            long count = this.count(nameWrapper);
            if (count > 0) {
                log.warn("分类名称已存在: {}", name);
                return false;
            }

            // 验证父分类是否存在
            Long parentId = null;
            if (categoryData.containsKey("parentId") && categoryData.get("parentId") != null) {
                try {
                    parentId = Long.valueOf(categoryData.get("parentId").toString());
                    if (parentId > 0) {
                        Category parentCategory = this.getById(parentId);
                        if (parentCategory == null) {
                            log.warn("父分类不存在，parentId: {}", parentId);
                            return false;
                        }
                    }
                } catch (Exception e) {
                    log.warn("父分类ID格式错误，使用默认值0", e);
                    parentId = 0L;
                }
            }

            // 构建分类对象
            Category category = Category.builder()
                    .name(name.trim())
                    .articleCount(0)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();

            // 设置可选字段
            if (categoryData.containsKey("description") && categoryData.get("description") != null) {
                category.setDescription((String) categoryData.get("description"));
            }

            if (parentId != null) {
                category.setParentId(parentId);
            } else {
                category.setParentId(0L);
            }

            if (categoryData.containsKey("sortOrder") && categoryData.get("sortOrder") != null) {
                try {
                    Integer sortOrder = Integer.valueOf(categoryData.get("sortOrder").toString());
                    category.setSortOrder(sortOrder);
                } catch (Exception e) {
                    log.warn("排序值格式错误，使用默认值0", e);
                    category.setSortOrder(0);
                }
            }

            boolean success = this.save(category);
            if (success) {
                log.info("分类创建成功，categoryId: {}, name: {}", category.getId(), category.getName());
            } else {
                log.error("分类创建失败");
            }

            return success;
        } catch (Exception e) {
            log.error("创建分类失败", e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean updateCategory(Long id, Map<String, Object> categoryData, HttpSession session) {
        try {
            Category category = this.getById(id);
            if (category == null) {
                log.warn("分类不存在，id: {}", id);
                return false;
            }

            boolean hasUpdate = false;

            // 检查分类名称是否已存在（排除自身）
            if (categoryData.containsKey("name") && categoryData.get("name") != null) {
                String newName = ((String) categoryData.get("name")).trim();
                if (StringUtils.hasText(newName) && !newName.equals(category.getName())) {
                    LambdaQueryWrapper<Category> nameWrapper = new LambdaQueryWrapper<>();
                    nameWrapper.eq(Category::getName, newName)
                            .ne(Category::getId, id);
                    long count = this.count(nameWrapper);
                    if (count > 0) {
                        log.warn("分类名称已存在: {}", newName);
                        return false;
                    }
                    category.setName(newName);
                    hasUpdate = true;
                }
            }

            if (categoryData.containsKey("description") && categoryData.get("description") != null) {
                String description = (String) categoryData.get("description");
                if (!Objects.equals(description, category.getDescription())) {
                    category.setDescription(description);
                    hasUpdate = true;
                }
            }

            if (categoryData.containsKey("parentId") && categoryData.get("parentId") != null) {
                try {
                    Long parentId = Long.valueOf(categoryData.get("parentId").toString());
                    // 防止设置自身为父分类
                    if (parentId.equals(id)) {
                        log.warn("不能设置自身为父分类");
                        return false;
                    }

                    // 验证父分类是否存在
                    if (parentId > 0) {
                        Category parentCategory = this.getById(parentId);
                        if (parentCategory == null) {
                            log.warn("父分类不存在，parentId: {}", parentId);
                            return false;
                        }
                    }

                    if (!Objects.equals(parentId, category.getParentId())) {
                        category.setParentId(parentId);
                        hasUpdate = true;
                    }
                } catch (Exception e) {
                    log.warn("父分类ID格式错误，跳过更新", e);
                }
            }

            if (categoryData.containsKey("sortOrder") && categoryData.get("sortOrder") != null) {
                try {
                    Integer sortOrder = Integer.valueOf(categoryData.get("sortOrder").toString());
                    if (!Objects.equals(sortOrder, category.getSortOrder())) {
                        category.setSortOrder(sortOrder);
                        hasUpdate = true;
                    }
                } catch (Exception e) {
                    log.warn("排序值格式错误，跳过更新", e);
                }
            }

            if (hasUpdate) {
                category.setUpdateTime(LocalDateTime.now());
                boolean success = this.updateById(category);
                if (success) {
                    log.info("分类更新成功，categoryId: {}", id);
                }
                return success;
            } else {
                log.info("没有需要更新的字段，categoryId: {}", id);
                return true;
            }
        } catch (Exception e) {
            log.error("更新分类失败，分类ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean deleteCategory(Long id, HttpSession session) {
        try {
            Category category = this.getById(id);
            if (category == null) {
                log.warn("分类不存在，id: {}", id);
                return false;
            }

            // 检查是否有子分类
            LambdaQueryWrapper<Category> childWrapper = new LambdaQueryWrapper<>();
            childWrapper.eq(Category::getParentId, id);
            long childCount = this.count(childWrapper);
            if (childCount > 0) {
                log.warn("该分类下有子分类，无法删除，categoryId: {}, childCount: {}", id, childCount);
                return false;
            }

            // 检查是否有文章使用该分类
            LambdaQueryWrapper<Article> articleWrapper = new LambdaQueryWrapper<>();
            articleWrapper.eq(Article::getCategoryId, id);
            long articleCount = articleMapper.selectCount(articleWrapper);
            if (articleCount > 0) {
                log.warn("该分类下有关联文章，无法删除，categoryId: {}, articleCount: {}", id, articleCount);
                return false;
            }

            boolean success = this.removeById(id);
            if (success) {
                log.info("分类删除成功，categoryId: {}, name: {}", id, category.getName());
            } else {
                log.error("分类删除失败，categoryId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("删除分类失败，分类ID: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean updateCategoryOrder(Long id, Integer sortOrder, HttpSession session) {
        try {
            Category category = this.getById(id);
            if (category == null) {
                log.warn("分类不存在，id: {}", id);
                return false;
            }

            LambdaUpdateWrapper<Category> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Category::getId, id)
                    .set(Category::getSortOrder, sortOrder)
                    .set(Category::getUpdateTime, LocalDateTime.now());

            boolean success = this.update(updateWrapper);
            if (success) {
                log.info("分类排序更新成功，categoryId: {}, sortOrder: {}", id, sortOrder);
            } else {
                log.error("分类排序更新失败，categoryId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("更新分类排序失败，分类ID: {}", id, e);
            return false;
        }
    }

    @Override
    public Category getCategoryDetail(Long id) {
        try {
            Category category = this.getById(id);
            if (category == null) {
                log.debug("分类不存在，id: {}", id);
            }
            return category;
        } catch (Exception e) {
            log.error("获取分类详情失败，id: {}", id, e);
            return null;
        }
    }

    @Override
    public List<Category> getAllCategories() {
        try {
            LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
            wrapper.orderByAsc(Category::getParentId)
                    .orderByAsc(Category::getSortOrder)
                    .orderByAsc(Category::getId);

            List<Category> categories = this.list(wrapper);
            log.debug("获取所有分类列表，数量: {}", categories.size());
            return categories;
        } catch (Exception e) {
            log.error("获取所有分类列表失败", e);
            return List.of();
        }
    }

    @Override
    public List<Map<String, Object>> getCategoryTree() {
        try {
            // 获取所有分类
            List<Category> allCategories = this.getAllCategories();

            // 构建分类树
            List<Map<String, Object>> categoryTree = new ArrayList<>();

            // 先找到所有顶级分类（parentId = 0）
            Map<Long, Map<String, Object>> categoryMap = new HashMap<>();

            for (Category category : allCategories) {
                Map<String, Object> node = new HashMap<>();
                node.put("id", category.getId());
                node.put("name", category.getName());
                node.put("description", category.getDescription());
                node.put("parentId", category.getParentId());
                node.put("sortOrder", category.getSortOrder());
                node.put("articleCount", category.getArticleCount());
                node.put("createTime", category.getCreateTime());
                node.put("updateTime", category.getUpdateTime());
                node.put("children", new ArrayList<Map<String, Object>>());

                categoryMap.put(category.getId(), node);
            }

            // 构建树结构
            for (Category category : allCategories) {
                Map<String, Object> node = categoryMap.get(category.getId());
                Long parentId = category.getParentId();

                if (parentId == null || parentId == 0) {
                    // 顶级分类
                    categoryTree.add(node);
                } else {
                    // 子分类，添加到父分类的children中
                    Map<String, Object> parentNode = categoryMap.get(parentId);
                    if (parentNode != null) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> children = (List<Map<String, Object>>) parentNode.get("children");
                        children.add(node);
                    }
                }
            }

            // 按sortOrder排序
            sortCategoryTree(categoryTree);

            log.debug("构建分类树完成，顶级分类数: {}", categoryTree.size());
            return categoryTree;
        } catch (Exception e) {
            log.error("构建分类树失败", e);
            return List.of();
        }
    }

    @Override
    public List<Category> getRootCategories() {
        try {
            LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Category::getParentId, 0)
                    .orderByAsc(Category::getSortOrder)
                    .orderByAsc(Category::getId);

            List<Category> categories = this.list(wrapper);
            log.debug("获取一级分类列表，数量: {}", categories.size());
            return categories;
        } catch (Exception e) {
            log.error("获取一级分类列表失败", e);
            return List.of();
        }
    }

    @Override
    public List<Category> getChildCategories(Long parentId) {
        try {
            LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Category::getParentId, parentId)
                    .orderByAsc(Category::getSortOrder)
                    .orderByAsc(Category::getId);

            List<Category> categories = this.list(wrapper);
            log.debug("获取子分类列表，parentId: {}, 数量: {}", parentId, categories.size());
            return categories;
        } catch (Exception e) {
            log.error("获取子分类列表失败，parentId: {}", parentId, e);
            return List.of();
        }
    }

    @Override
    public Integer getCategoryArticleCount(Long id) {
        try {
            // 先获取分类本身
            Category category = this.getById(id);
            if (category == null) {
                log.warn("分类不存在，id: {}", id);
                return 0;
            }

            // 统计该分类下的文章数量
            LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Article::getCategoryId, id);

            int count = Math.toIntExact(articleMapper.selectCount(wrapper));
            log.debug("获取分类文章数量，categoryId: {}, count: {}", id, count);
            return count;
        } catch (Exception e) {
            log.error("获取分类文章数量失败，categoryId: {}", id, e);
            return 0;
        }
    }

    /**
     * 对分类树进行排序
     */
    @SuppressWarnings("unchecked")
    private void sortCategoryTree(List<Map<String, Object>> categoryTree) {
        if (categoryTree == null || categoryTree.isEmpty()) {
            return;
        }

        // 按sortOrder排序
        categoryTree.sort((a, b) -> {
            Integer orderA = (Integer) a.get("sortOrder");
            Integer orderB = (Integer) b.get("sortOrder");
            if (orderA == null) orderA = 0;
            if (orderB == null) orderB = 0;
            return orderA.compareTo(orderB);
        });

        // 递归排序子节点
        for (Map<String, Object> node : categoryTree) {
            List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
            if (children != null && !children.isEmpty()) {
                sortCategoryTree(children);
            }
        }
    }

    /**
     * 更新分类文章数量（内部方法，可用于定时任务）
     */
    @Transactional
    public void updateCategoryArticleCounts() {
        try {
            List<Category> categories = this.getAllCategories();

            for (Category category : categories) {
                Long categoryId = category.getId();
                Integer articleCount = getCategoryArticleCount(categoryId);

                if (!Objects.equals(articleCount, category.getArticleCount())) {
                    category.setArticleCount(articleCount);
                    category.setUpdateTime(LocalDateTime.now());
                    this.updateById(category);
                    log.debug("更新分类文章数量，categoryId: {}, name: {}, count: {}",
                            categoryId, category.getName(), articleCount);
                }
            }

            log.info("分类文章数量更新完成，处理分类数: {}", categories.size());
        } catch (Exception e) {
            log.error("更新分类文章数量失败", e);
        }
    }
}