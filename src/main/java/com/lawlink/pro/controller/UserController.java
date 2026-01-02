package com.lawlink.pro.controller;

import com.lawlink.pro.config.SecurityConfig;
import com.lawlink.pro.entity.User;
import com.lawlink.pro.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // 头像存储路径
    private final Path avatarStorageLocation;

    public UserController() {
        // 使用项目目录下的uploads/avatars文件夹，与文件上传路径保持一致
        String avatarDir = System.getProperty("user.dir") + "/uploads/avatars";
        this.avatarStorageLocation = Paths.get(avatarDir).toAbsolutePath().normalize();
        
        try {
            Files.createDirectories(this.avatarStorageLocation);
            logger.info("头像存储目录已创建: {}", this.avatarStorageLocation);
        } catch (Exception ex) {
            logger.error("无法创建头像存储目录: {}", this.avatarStorageLocation, ex);
            throw new RuntimeException("Could not create the directory where the avatars will be stored.", ex);
        }
    }

    @GetMapping("/lawyers")
    public List<User> getLawyers() {
        // 返回所有律师 + 在手案件数（可加caseCount字段）
        return userMapper.selectLawyersWithCaseCount();
    }

    @GetMapping("/list")
    public List<User> list() {
        return userMapper.selectAll();
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/profile")
    public ResponseEntity<?> getProfile() {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.badRequest().body("用户未登录");
        }

        User user = userMapper.selectById(currentUserId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        // 不返回密码
        user.setPassword(null);
        return ResponseEntity.ok(user);
    }

    /**
     * 更新头像
     */
    @PostMapping("/avatar")
    public ResponseEntity<?> uploadAvatar(@RequestParam("file") MultipartFile file) {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.badRequest().body("用户未登录");
        }

        // 验证文件
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("请选择要上传的头像");
        }

        // 检查文件大小 (限制为2MB)
        if (file.getSize() > 2 * 1024 * 1024) {
            return ResponseEntity.badRequest().body("头像大小不能超过2MB");
        }

        // 检查文件类型（只允许图片）
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body("只允许上传图片文件");
        }

        try {
            // 生成唯一文件名
            String originalFilename = file.getOriginalFilename();
            String fileExtension = "";
            if (originalFilename != null) {
                int lastDotIndex = originalFilename.lastIndexOf(".");
                if (lastDotIndex > 0 && lastDotIndex < originalFilename.length() - 1) {
                    fileExtension = originalFilename.substring(lastDotIndex);
                }
            }
            String uniqueFilename = UUID.randomUUID().toString() + fileExtension;

            // 保存文件到磁盘
            Path targetLocation = this.avatarStorageLocation.resolve(uniqueFilename).normalize();
            
            // 安全检查
            if (!targetLocation.startsWith(this.avatarStorageLocation)) {
                return ResponseEntity.badRequest().body("无效的文件路径");
            }
            
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            logger.info("头像已保存到: {}", targetLocation);

            // 获取旧头像路径（如果有）
            User user = userMapper.selectById(currentUserId);
            String oldAvatar = user != null ? user.getAvatar() : null;

            // 更新数据库中的头像路径（存储相对路径）
            String avatarPath = "/api/user/avatar/" + uniqueFilename;
            if (user != null) {
                user.setAvatar(avatarPath);
                userMapper.updateUser(user);
            }

            // 删除旧头像文件（如果存在且不是默认头像）
            if (oldAvatar != null && oldAvatar.startsWith("/api/user/avatar/")) {
                try {
                    String oldFilename = oldAvatar.substring(oldAvatar.lastIndexOf("/") + 1);
                    Path oldFilePath = this.avatarStorageLocation.resolve(oldFilename);
                    Files.deleteIfExists(oldFilePath);
                } catch (Exception e) {
                    logger.warn("删除旧头像失败: {}", oldAvatar, e);
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("avatar", avatarPath);
            result.put("message", "头像上传成功");
            
            return ResponseEntity.ok(result);

        } catch (IOException ex) {
            logger.error("头像上传失败", ex);
            return ResponseEntity.internalServerError().body("头像上传失败: " + ex.getMessage());
        } catch (Exception ex) {
            logger.error("头像上传过程中发生未知错误", ex);
            return ResponseEntity.internalServerError().body("头像上传失败: " + ex.getMessage());
        }
    }

    /**
     * 获取头像文件
     */
    @GetMapping("/avatar/{filename}")
    public ResponseEntity<?> getAvatar(@PathVariable String filename) {
        try {
            Path filePath = this.avatarStorageLocation.resolve(filename).normalize();
            
            // 安全检查
            if (!filePath.startsWith(this.avatarStorageLocation)) {
                return ResponseEntity.status(403).build();
            }
            
            if (Files.exists(filePath) && Files.isReadable(filePath)) {
                byte[] fileContent = Files.readAllBytes(filePath);
                String contentType = Files.probeContentType(filePath);
                return ResponseEntity.ok()
                        .header("Content-Type", contentType != null ? contentType : "image/jpeg")
                        .body(fileContent);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception ex) {
            logger.error("获取头像失败", ex);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 更新个人信息
     */
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestBody Map<String, Object> profileData) {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.badRequest().body("用户未登录");
        }

        try {
            User user = userMapper.selectById(currentUserId);
            if (user == null) {
                return ResponseEntity.notFound().build();
            }

            // 更新允许修改的字段
            if (profileData.containsKey("realName")) {
                user.setRealName((String) profileData.get("realName"));
            }
            if (profileData.containsKey("phone")) {
                user.setPhone((String) profileData.get("phone"));
            }
            if (profileData.containsKey("email")) {
                user.setEmail((String) profileData.get("email"));
            }

            int result = userMapper.updateUser(user);
            if (result > 0) {
                // 不返回密码
                user.setPassword(null);
                return ResponseEntity.ok(user);
            } else {
                return ResponseEntity.internalServerError().body("更新失败");
            }
        } catch (Exception ex) {
            logger.error("更新个人信息失败", ex);
            return ResponseEntity.internalServerError().body("更新失败: " + ex.getMessage());
        }
    }

    /**
     * 修改密码
     */
    @PutMapping("/password")
    public ResponseEntity<?> updatePassword(@RequestBody Map<String, String> passwordData) {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.badRequest().body("用户未登录");
        }

        String oldPassword = passwordData.get("oldPassword");
        String newPassword = passwordData.get("newPassword");

        if (oldPassword == null || newPassword == null || oldPassword.isEmpty() || newPassword.isEmpty()) {
            return ResponseEntity.badRequest().body("密码不能为空");
        }

        if (newPassword.length() < 6) {
            return ResponseEntity.badRequest().body("新密码长度至少6位");
        }

        try {
            User user = userMapper.selectById(currentUserId);
            if (user == null) {
                return ResponseEntity.notFound().build();
            }

            // 验证旧密码（使用BCrypt验证）
            if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
                return ResponseEntity.badRequest().body("当前密码不正确");
            }

            // 加密新密码并更新
            user.setPassword(passwordEncoder.encode(newPassword));
            int result = userMapper.updateUser(user);
            
            if (result > 0) {
                return ResponseEntity.ok(Map.of("message", "密码修改成功"));
            } else {
                return ResponseEntity.internalServerError().body("密码修改失败");
            }
        } catch (Exception ex) {
            logger.error("修改密码失败", ex);
            return ResponseEntity.internalServerError().body("密码修改失败: " + ex.getMessage());
        }
    }
}