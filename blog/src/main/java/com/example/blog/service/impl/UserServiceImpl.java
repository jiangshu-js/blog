package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.blog.entity.User;
import com.example.blog.mapper.UserMapper;
import com.example.blog.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    @Transactional
    public boolean register(String username, String password, String email,
                            String avatar, String gender, String signature) {
        try {
            // 检查用户名是否已存在
            if (checkUsernameExists(username)) {
                log.warn("用户名已存在: {}", username);
                return false;
            }

            // 检查邮箱是否已存在（如果提供了邮箱）
            if (StringUtils.hasText(email) && checkEmailExists(email)) {
                log.warn("邮箱已存在: {}", email);
                return false;
            }

            // 构建用户对象
            User user = User.builder()
                    .username(username.trim())
                    .password(passwordEncoder.encode(password)) // 加密密码
                    .email(email != null ? email.trim() : null)
                    .avatar(avatar != null ? avatar.trim() : null)
                    .gender(gender != null ? gender.trim() : "未知")
                    .signature(signature != null ? signature.trim() : null)
                    .role("USER") // 默认普通用户
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();

            boolean success = this.save(user);
            if (success) {
                log.info("用户注册成功，userId: {}, username: {}", user.getId(), user.getUsername());
            } else {
                log.error("用户注册失败，username: {}", username);
            }

            return success;
        } catch (Exception e) {
            log.error("用户注册失败，username: {}", username, e);
            return false;
        }
    }

    @Override
    public User login(String username, String password) {
        try {
            // 根据用户名查找用户
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, username.trim());

            User user = this.getOne(wrapper);
            if (user == null) {
                log.warn("用户不存在，username: {}", username);
                return null;
            }

            // 验证密码
            if (!passwordEncoder.matches(password, user.getPassword())) {
                log.warn("密码验证失败，username: {}", username);
                return null;
            }

            // 更新最后登录时间
            LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(User::getId, user.getId())
                    .set(User::getLastLoginTime, LocalDateTime.now())
                    .set(User::getUpdateTime, LocalDateTime.now());
            this.update(updateWrapper);

            log.info("用户登录成功，userId: {}, username: {}", user.getId(), user.getUsername());
            return user;
        } catch (Exception e) {
            log.error("用户登录失败，username: {}", username, e);
            return null;
        }
    }

    @Override
    public User getUserById(Long id) {
        try {
            User user = this.getById(id);
            if (user == null) {
                log.debug("用户不存在，id: {}", id);
            }
            return user;
        } catch (Exception e) {
            log.error("获取用户失败，id: {}", id, e);
            return null;
        }
    }

    @Override
    @Transactional
    public boolean updateUser(Long id, Map<String, Object> updateData) {
        try {
            User user = this.getById(id);
            if (user == null) {
                log.warn("用户不存在，id: {}", id);
                return false;
            }

            boolean hasUpdate = false;

            // 更新邮箱（如果提供且与当前不同）
            if (updateData.containsKey("email") && updateData.get("email") != null) {
                String newEmail = ((String) updateData.get("email")).trim();
                if (StringUtils.hasText(newEmail) && !newEmail.equals(user.getEmail())) {
                    // 检查邮箱是否已被其他用户使用
                    LambdaQueryWrapper<User> emailWrapper = new LambdaQueryWrapper<>();
                    emailWrapper.eq(User::getEmail, newEmail)
                            .ne(User::getId, id);
                    long count = this.count(emailWrapper);
                    if (count > 0) {
                        log.warn("邮箱已被使用: {}", newEmail);
                        return false;
                    }
                    user.setEmail(newEmail);
                    hasUpdate = true;
                }
            }

            // 更新头像
            if (updateData.containsKey("avatar") && updateData.get("avatar") != null) {
                String avatar = ((String) updateData.get("avatar")).trim();
                if (!avatar.equals(user.getAvatar())) {
                    user.setAvatar(avatar);
                    hasUpdate = true;
                }
            }

            // 更新性别
            if (updateData.containsKey("gender") && updateData.get("gender") != null) {
                String gender = ((String) updateData.get("gender")).trim();
                if (!gender.equals(user.getGender())) {
                    user.setGender(gender);
                    hasUpdate = true;
                }
            }

            // 更新签名
            if (updateData.containsKey("signature") && updateData.get("signature") != null) {
                String signature = ((String) updateData.get("signature")).trim();
                if (!signature.equals(user.getSignature())) {
                    user.setSignature(signature);
                    hasUpdate = true;
                }
            }

            // 更新密码
            if (updateData.containsKey("password") && updateData.get("password") != null) {
                String newPassword = ((String) updateData.get("password")).trim();
                if (StringUtils.hasText(newPassword)) {
                    // 密码强度检查（可选）
                    if (newPassword.length() < 6) {
                        log.warn("密码长度至少6位");
                        return false;
                    }
                    user.setPassword(passwordEncoder.encode(newPassword));
                    hasUpdate = true;
                }
            }

            if (hasUpdate) {
                user.setUpdateTime(LocalDateTime.now());
                boolean success = this.updateById(user);
                if (success) {
                    log.info("用户信息更新成功，userId: {}", id);
                }
                return success;
            } else {
                log.info("没有需要更新的字段，userId: {}", id);
                return true;
            }
        } catch (Exception e) {
            log.error("更新用户信息失败，userId: {}", id, e);
            return false;
        }
    }

    @Override
    public Page<User> getAllUsers(Integer page, Integer size) {
        try {
            Page<User> pageParam = new Page<>(page, size);
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.orderByDesc(User::getCreateTime);

            Page<User> result = this.page(pageParam, wrapper);
            log.debug("获取所有用户列表，page: {}, size: {}, total: {}", page, size, result.getTotal());
            return result;
        } catch (Exception e) {
            log.error("获取所有用户列表失败，page: {}, size: {}", page, size, e);
            return new Page<>(page, size);
        }
    }

    @Override
    @Transactional
    public boolean deleteUser(Long id, Long operatorId) {
        try {
            User user = this.getById(id);
            if (user == null) {
                log.warn("用户不存在，id: {}", id);
                return false;
            }

            // 记录删除操作者信息（可选）
            log.info("管理员 {} 删除用户: {} (ID: {})", operatorId, user.getUsername(), id);

            boolean success = this.removeById(id);
            if (success) {
                log.info("用户删除成功，userId: {}, username: {}", id, user.getUsername());
            } else {
                log.error("用户删除失败，userId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("删除用户失败，userId: {}", id, e);
            return false;
        }
    }

    @Override
    @Transactional
    public boolean updateUserRole(Long id, String role, Long operatorId) {
        try {
            User user = this.getById(id);
            if (user == null) {
                log.warn("用户不存在，id: {}", id);
                return false;
            }

            // 验证角色值
            if (!"ADMIN".equals(role) && !"USER".equals(role)) {
                log.warn("无效的角色值: {}", role);
                return false;
            }

            // 记录操作者信息
            log.info("管理员 {} 修改用户 {} 角色: {} -> {}",
                    operatorId, user.getUsername(), user.getRole(), role);

            LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(User::getId, id)
                    .set(User::getRole, role)
                    .set(User::getUpdateTime, LocalDateTime.now());

            boolean success = this.update(updateWrapper);
            if (success) {
                log.info("用户角色更新成功，userId: {}, newRole: {}", id, role);
            } else {
                log.error("用户角色更新失败，userId: {}", id);
            }

            return success;
        } catch (Exception e) {
            log.error("更新用户角色失败，userId: {}, role: {}", id, role, e);
            return false;
        }
    }

    @Override
    public Page<User> searchUsers(String keyword, Integer page, Integer size) {
        try {
            if (!StringUtils.hasText(keyword)) {
                log.warn("搜索关键词不能为空");
                return new Page<>(page, size);
            }

            Page<User> pageParam = new Page<>(page, size);
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

            // 搜索用户名、邮箱
            wrapper.and(w -> w.like(User::getUsername, keyword)
                            .or()
                            .like(User::getEmail, keyword)
                            .or()
                            .like(User::getSignature, keyword))
                    .orderByDesc(User::getCreateTime);

            Page<User> result = this.page(pageParam, wrapper);
            log.debug("搜索用户，keyword: {}, page: {}, size: {}, total: {}",
                    keyword, page, size, result.getTotal());
            return result;
        } catch (Exception e) {
            log.error("搜索用户失败，keyword: {}, page: {}, size: {}", keyword, page, size, e);
            return new Page<>(page, size);
        }
    }

    @Override
    public boolean checkUsernameExists(String username) {
        try {
            if (!StringUtils.hasText(username)) {
                return false;
            }

            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, username.trim());

            long count = this.count(wrapper);
            boolean exists = count > 0;
            log.debug("检查用户名是否存在，username: {}, exists: {}", username, exists);
            return exists;
        } catch (Exception e) {
            log.error("检查用户名是否存在失败，username: {}", username, e);
            return false;
        }
    }

    @Override
    public boolean checkEmailExists(String email) {
        try {
            if (!StringUtils.hasText(email)) {
                return false;
            }

            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getEmail, email.trim());

            long count = this.count(wrapper);
            boolean exists = count > 0;
            log.debug("检查邮箱是否存在，email: {}, exists: {}", email, exists);
            return exists;
        } catch (Exception e) {
            log.error("检查邮箱是否存在失败，email: {}", email, e);
            return false;
        }
    }

    /**
     * 统计用户总数
     */
    public long countTotalUsers() {
        try {
            long count = this.count();
            log.debug("统计用户总数: {}", count);
            return count;
        } catch (Exception e) {
            log.error("统计用户总数失败", e);
            return 0;
        }
    }

    /**
     * 获取活跃用户（近期登录）
     */
    public Page<User> getActiveUsers(Integer page, Integer size) {
        try {
            Page<User> pageParam = new Page<>(page, size);
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.isNotNull(User::getLastLoginTime)
                    .orderByDesc(User::getLastLoginTime);

            Page<User> result = this.page(pageParam, wrapper);
            log.debug("获取活跃用户，page: {}, size: {}, total: {}", page, size, result.getTotal());
            return result;
        } catch (Exception e) {
            log.error("获取活跃用户失败，page: {}, size: {}", page, size, e);
            return new Page<>(page, size);
        }
    }

    /**
     * 批量更新用户最后登录时间（内部方法）
     */
    @Transactional
    public void batchUpdateLastLoginTime() {
        try {
            // 可以用于定时任务，清理长时间未登录的用户
            LocalDateTime threshold = LocalDateTime.now().minusDays(180); // 6个月前
            LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.lt(User::getLastLoginTime, threshold)
                    .set(User::getUpdateTime, LocalDateTime.now());

            int updatedCount = userMapper.update(null, updateWrapper);
            log.info("批量更新用户最后登录时间，更新数量: {}", updatedCount);
        } catch (Exception e) {
            log.error("批量更新用户最后登录时间失败", e);
        }
    }
}