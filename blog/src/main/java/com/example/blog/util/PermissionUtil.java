package com.example.blog.util;

import com.example.blog.entity.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

@Component
public class PermissionUtil {

    /**
     * 检查用户是否已登录
     */
    public boolean isLoggedIn(HttpSession session) {
        return session.getAttribute("userId") != null && session.getAttribute("user") != null;
    }

    /**
     * 获取当前登录用户ID
     */
    public Long getCurrentUserId(HttpSession session) {
        if (!isLoggedIn(session)) {
            return null;
        }
        return (Long) session.getAttribute("userId");
    }

    /**
     * 检查当前用户是否为管理员
     */
    public boolean isAdmin(HttpSession session) {
        if (!isLoggedIn(session)) {
            return false;
        }
        User user = (User) session.getAttribute("user");
        // 假设角色字段为 "ADMIN" 表示管理员，"USER" 表示普通用户
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }

    /**
     * 检查当前用户是否为数据所有者或管理员（核心校验方法）
     * @param session 当前会话
     * @param targetUserId 目标数据所属用户ID
     * @return true=有权限，false=无权限
     */
    public boolean isOwnerOrAdmin(HttpSession session, Long targetUserId) {
        if (!isLoggedIn(session)) {
            return false;
        }
        // 管理员直接拥有权限
        if (isAdmin(session)) {
            return true;
        }
        // 普通用户仅拥有自身数据权限
        Long currentUserId = getCurrentUserId(session);
        return currentUserId != null && currentUserId.equals(targetUserId);
    }
}