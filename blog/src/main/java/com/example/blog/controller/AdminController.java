package com.example.blog.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.blog.entity.User;
import com.example.blog.service.UserService;
import com.example.blog.util.PermissionUtil;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/user")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final PermissionUtil permissionUtil; // 注入统一权限工具类

    /**
     * 获取所有用户（分页）- 仅管理员
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllUsers(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 统一权限校验
        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限访问，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        Page<User> userPage = userService.getAllUsers(page, size);

        // 隐藏密码
        userPage.getRecords().forEach(user -> user.setPassword(null));

        result.put("success", true);
        result.put("data", userPage);
        return ResponseEntity.ok(result);
    }

    /**
     * 删除用户 - 仅管理员
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteUser(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限访问，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        // 禁止删除自身（可选，增加安全防护）
        Long operatorId = permissionUtil.getCurrentUserId(session);
        if (id.equals(operatorId)) {
            result.put("success", false);
            result.put("message", "禁止删除自身管理员账号");
            return ResponseEntity.badRequest().body(result);
        }

        boolean success = userService.deleteUser(id, operatorId);

        if (success) {
            result.put("success", true);
            result.put("message", "删除成功");
        } else {
            result.put("success", false);
            result.put("message", "删除失败，可能是用户不存在");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 修改用户角色 - 仅管理员
     */
    @PutMapping("/{id}/role")
    public ResponseEntity<Map<String, Object>> updateUserRole(
            @PathVariable Long id,
            @RequestParam String role,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限访问，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        // 角色校验
        if (!StringUtils.hasText(role) || (!"ADMIN".equals(role) && !"USER".equals(role))) {
            result.put("success", false);
            result.put("message", "角色必须是 ADMIN 或 USER");
            return ResponseEntity.badRequest().body(result);
        }

        // 禁止修改自身角色（可选，增加安全防护）
        Long operatorId = permissionUtil.getCurrentUserId(session);
        if (id.equals(operatorId)) {
            result.put("success", false);
            result.put("message", "禁止修改自身角色");
            return ResponseEntity.badRequest().body(result);
        }

        boolean success = userService.updateUserRole(id, role, operatorId);

        if (success) {
            result.put("success", true);
            result.put("message", "角色更新成功");
        } else {
            result.put("success", false);
            result.put("message", "角色更新失败");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 搜索用户 - 仅管理员
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchUsers(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限访问，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        if (!StringUtils.hasText(keyword)) {
            result.put("success", false);
            result.put("message", "搜索关键词不能为空");
            return ResponseEntity.badRequest().body(result);
        }

        Page<User> userPage = userService.searchUsers(keyword, page, size);

        // 隐藏密码
        userPage.getRecords().forEach(user -> user.setPassword(null));

        result.put("success", true);
        result.put("data", userPage);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取用户详情（管理员可查看完整信息）- 仅管理员
     */
    @GetMapping("/detail/{id}")
    public ResponseEntity<Map<String, Object>> getUserDetail(
            @PathVariable Long id,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        if (!permissionUtil.isAdmin(session)) {
            result.put("success", false);
            result.put("message", "无权限访问，仅管理员可操作");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
        }

        User user = userService.getUserById(id);
        if (user == null) {
            result.put("success", false);
            result.put("message", "用户不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // 隐藏密码，其余信息管理员可查看
        user.setPassword(null);

        result.put("success", true);
        result.put("user", user);
        return ResponseEntity.ok(result);
    }
}