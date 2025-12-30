package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    /**
     * 获取分类详情（包含子分类数量）
     */
    @Select("SELECT c.*, " +
            "(SELECT COUNT(*) FROM category child WHERE child.parent_id = c.id) as child_count, " +
            "(SELECT COUNT(*) FROM article a WHERE a.category_id = c.id AND a.status = 1) as published_article_count " +
            "FROM category c " +
            "WHERE c.id = #{id}")
    Map<String, Object> selectCategoryDetail(@Param("id") Long id);

    /**
     * 获取分类树形结构（单次查询）
     */
    @Select("WITH RECURSIVE category_tree AS (" +
            "  SELECT id, name, description, parent_id, sort_order, article_count, create_time, update_time, " +
            "         0 as level, CAST(id AS CHAR(255)) as path " +
            "  FROM category " +
            "  WHERE parent_id = 0 " +
            "  UNION ALL " +
            "  SELECT c.id, c.name, c.description, c.parent_id, c.sort_order, c.article_count, " +
            "         c.create_time, c.update_time, ct.level + 1, CONCAT(ct.path, '-', c.id) " +
            "  FROM category c " +
            "  INNER JOIN category_tree ct ON c.parent_id = ct.id " +
            ") " +
            "SELECT * FROM category_tree " +
            "ORDER BY path, sort_order")
    List<Map<String, Object>> selectCategoryTree();

    /**
     * 获取分类路径（从顶级分类到当前分类）
     */
    @Select("SELECT GROUP_CONCAT(name ORDER BY path) as category_path " +
            "FROM (" +
            "  SELECT c.name, CAST(c.id AS CHAR(255)) as path " +
            "  FROM category c " +
            "  WHERE FIND_IN_SET(c.id, (SELECT GROUP_CONCAT(id) FROM (" +
            "    WITH RECURSIVE category_path AS (" +
            "      SELECT id, parent_id " +
            "      FROM category " +
            "      WHERE id = #{categoryId} " +
            "      UNION ALL " +
            "      SELECT cp.id, c.parent_id " +
            "      FROM category c " +
            "      INNER JOIN category_path cp ON c.id = cp.parent_id " +
            "    ) " +
            "    SELECT id FROM category_path" +
            "  ) AS ids))" +
            ") AS temp")
    String selectCategoryPath(@Param("categoryId") Long categoryId);

    /**
     * 批量更新分类排序
     */
    @Select("UPDATE category SET sort_order = #{sortOrder}, update_time = NOW() WHERE id = #{id}")
    int updateSortOrder(@Param("id") Long id, @Param("sortOrder") Integer sortOrder);

    /**
     * 获取分类及子分类ID列表
     */
    @Select("WITH RECURSIVE category_ids AS (" +
            "  SELECT id " +
            "  FROM category " +
            "  WHERE id = #{categoryId} " +
            "  UNION ALL " +
            "  SELECT c.id " +
            "  FROM category c " +
            "  INNER JOIN category_ids ci ON c.parent_id = ci.id " +
            ") " +
            "SELECT id FROM category_ids")
    List<Long> selectCategoryAndChildrenIds(@Param("categoryId") Long categoryId);
}