package com.example.blog.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.blog.entity.User;

import java.util.Map;

public interface UserService {

    /**
     * 用户注册
     */
    boolean register(String username, String password, String email,
                     String avatar, String gender, String signature);

    /**
     * 用户登录
     */
    User login(String username, String password);

    /**
     * 根据ID获取用户
     */
    User getUserById(Long id);

    /**
     * 更新用户信息
     */
    boolean updateUser(Long id, Map<String, Object> updateData);

    /**
     * 获取所有用户（分页）- 管理员
     */
    Page<User> getAllUsers(Integer page, Integer size);

    /**
     * 删除用户 - 管理员
     */
    boolean deleteUser(Long id, Long operatorId);

    /**
     * 修改用户角色 - 管理员
     */
    boolean updateUserRole(Long id, String role, Long operatorId);

    /**
     * 搜索用户 - 管理员
     */
    Page<User> searchUsers(String keyword, Integer page, Integer size);

    /**
     * 检查用户名是否存在
     */
    boolean checkUsernameExists(String username);

    /**
     * 检查邮箱是否存在
     */
    boolean checkEmailExists(String email);
}