package com.example.blog.controller;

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
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final PermissionUtil permissionUtil;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String avatar,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String signature,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        // 参数验证
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            result.put("success", false);
            result.put("message", "用户名和密码不能为空");
            return ResponseEntity.badRequest().body(result);
        }

        if (username.length() < 3 || username.length() > 20) {
            result.put("success", false);
            result.put("message", "用户名长度必须在3-20个字符之间");
            return ResponseEntity.badRequest().body(result);
        }

        if (password.length() < 6) {
            result.put("success", false);
            result.put("message", "密码长度至少6位");
            return ResponseEntity.badRequest().body(result);
        }

        if (email != null && !email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            result.put("success", false);
            result.put("message", "邮箱格式不正确");
            return ResponseEntity.badRequest().body(result);
        }

        // 注册用户
        boolean success = userService.register(username, password, email, avatar, gender, signature);

        if (success) {
            result.put("success", true);
            result.put("message", "注册成功");
            return ResponseEntity.ok(result);
        } else {
            result.put("success", false);
            result.put("message", "用户名或邮箱已存在");
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestParam String username,
            @RequestParam String password,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        User user = userService.login(username, password);

        if (user == null) {
            result.put("success", false);
            result.put("message", "用户名或密码错误");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 将用户信息存入session（不存储密码）
        User sessionUser = new User();
        sessionUser.setId(user.getId());
        sessionUser.setUsername(user.getUsername());
        sessionUser.setEmail(user.getEmail());
        sessionUser.setAvatar(user.getAvatar());
        sessionUser.setGender(user.getGender());
        sessionUser.setSignature(user.getSignature());
        sessionUser.setRole(user.getRole());
        sessionUser.setCreateTime(user.getCreateTime());

        session.setAttribute("user", sessionUser);
        session.setAttribute("userId", user.getId());

        result.put("success", true);
        result.put("message", "登录成功");
        result.put("user", sessionUser);
        return ResponseEntity.ok(result);
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentUser(HttpSession session) {
        Map<String, Object> result = new HashMap<>();

        User user = (User) session.getAttribute("user");
        if (user == null) {
            result.put("success", false);
            result.put("message", "用户未登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        // 从数据库获取最新数据
        User currentUser = userService.getUserById(user.getId());
        if (currentUser != null) {
            currentUser.setPassword(null); // 隐藏密码
            result.put("success", true);
            result.put("user", currentUser);
        } else {
            result.put("success", false);
            result.put("message", "用户不存在");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 用户注销
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpSession session) {
        session.invalidate();

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "注销成功");
        return ResponseEntity.ok(result);
    }

    /**
     * 更新用户信息（仅可更新自身信息）
     */
    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String avatar,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String signature,
            @RequestParam(required = false) String password,
            HttpSession session) {

        Map<String, Object> result = new HashMap<>();

        Long currentUserId = permissionUtil.getCurrentUserId(session);
        if (currentUserId == null) {
            result.put("success", false);
            result.put("message", "用户未登录");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        Map<String, Object> updateData = new HashMap<>();
        if (StringUtils.hasText(email)) updateData.put("email", email);
        if (StringUtils.hasText(avatar)) updateData.put("avatar", avatar);
        if (StringUtils.hasText(gender)) updateData.put("gender", gender);
        if (StringUtils.hasText(signature)) updateData.put("signature", signature);
        if (StringUtils.hasText(password)) updateData.put("password", password);

        // 仅允许更新自身信息
        boolean success = userService.updateUser(currentUserId, updateData);

        if (success) {
            result.put("success", true);
            result.put("message", "更新成功");

            // 更新session中的用户信息
            User updatedUser = userService.getUserById(currentUserId);
            if (updatedUser != null) {
                updatedUser.setPassword(null);
                session.setAttribute("user", updatedUser);
            }
        } else {
            result.put("success", false);
            result.put("message", "更新失败，可能是邮箱已被使用");
        }

        return ResponseEntity.ok(result);
    }

    /**
     * 获取用户公开信息（所有用户均可查看公开信息，敏感信息隐藏）
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getUserById(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();

        User user = userService.getUserById(id);
        if (user == null) {
            result.put("success", false);
            result.put("message", "用户不存在");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }

        // 隐藏敏感信息，仅返回公开信息
        user.setPassword(null);
        user.setEmail(null);
        user.setLastLoginTime(null);
        user.setCreateTime(null);
        user.setUpdateTime(null);

        result.put("success", true);
        result.put("user", user);
        return ResponseEntity.ok(result);
    }
}