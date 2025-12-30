package com.example.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.blog.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据用户名获取用户（包含密码）
     */
    @Select("SELECT * FROM user WHERE username = #{username}")
    User selectByUsername(@Param("username") String username);

    /**
     * 根据邮箱获取用户
     */
    @Select("SELECT * FROM user WHERE email = #{email}")
    User selectByEmail(@Param("email") String email);

    /**
     * 更新用户最后登录时间
     */
    @Update("UPDATE user SET last_login_time = #{lastLoginTime}, update_time = NOW() WHERE id = #{id}")
    int updateLastLoginTime(@Param("id") Long id, @Param("lastLoginTime") LocalDateTime lastLoginTime);

    /**
     * 获取用户统计信息
     */
    @Select("SELECT " +
            "COUNT(*) as total_count, " +
            "COUNT(CASE WHEN role = 'ADMIN' THEN 1 END) as admin_count, " +
            "COUNT(CASE WHEN role = 'USER' THEN 1 END) as user_count, " +
            "COUNT(CASE WHEN last_login_time > DATE_SUB(NOW(), INTERVAL 30 DAY) THEN 1 END) as active_count, " +
            "DATE(create_time) as create_date " +
            "FROM user " +
            "GROUP BY DATE(create_time) " +
            "ORDER BY create_date DESC " +
            "LIMIT 30")
    List<Map<String, Object>> selectUserStats();

    /**
     * 根据用户名或邮箱搜索用户
     */
    @Select("<script>" +
            "SELECT * FROM user " +
            "WHERE 1=1 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "  AND (username LIKE CONCAT('%', #{keyword}, '%') " +
            "       OR email LIKE CONCAT('%', #{keyword}, '%') " +
            "       OR signature LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "ORDER BY create_time DESC " +
            "LIMIT #{limit} OFFSET #{offset}" +
            "</script>")
    List<User> searchUsers(@Param("keyword") String keyword,
                           @Param("offset") int offset,
                           @Param("limit") int limit);

    /**
     * 统计搜索用户数量
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM user " +
            "WHERE 1=1 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "  AND (username LIKE CONCAT('%', #{keyword}, '%') " +
            "       OR email LIKE CONCAT('%', #{keyword}, '%') " +
            "       OR signature LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "</script>")
    long countSearchUsers(@Param("keyword") String keyword);

    /**
     * 批量更新用户状态
     */
    @Update("UPDATE user SET update_time = NOW() WHERE id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>" +
            "  #{id}" +
            "</foreach>")
    int batchUpdateStatus(@Param("ids") List<Long> ids);
}