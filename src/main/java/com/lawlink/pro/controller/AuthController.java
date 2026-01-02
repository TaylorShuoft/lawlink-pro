package com.lawlink.pro.controller;

import com.lawlink.pro.entity.User;
import com.lawlink.pro.mapper.UserMapper;
import com.lawlink.pro.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;

@RestController
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    // 登录请求参数
    record LoginRequest(String username, String password) {}

    // 登录响应
    record LoginResponse(String token, Long userId, String username, String role) {}

    @PostMapping("/api/auth/login")  // 路径修复：加 /api/auth/
    public LoginResponse login(@RequestBody LoginRequest request) {
        // 调试日志：打印前端传来的用户名和密码
        logger.debug("登录请求 - 用户名: {}", request.username());
        logger.debug("登录请求 - 密码: {}", request.password());

        User user = userMapper.selectByUsername(request.username());
        if (user == null) {
            logger.warn("登录失败：用户名不存在: {}", request.username());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名不存在");
        }

        // 打印数据库哈希密码（调试用）
        logger.debug("数据库哈希密码: {}", user.getPassword());

        // BCrypt校验密码
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            logger.warn("密码校验失败 - 用户名: {}, 前端密码: {}", request.username(), request.password());
            logger.debug("数据库哈希: {}", user.getPassword());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "密码错误");
        }

        if (user.getStatus() != 1) {
            logger.warn("账号已被禁用: {}", request.username());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已被禁用");
        }

        // 生成JWT token
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole(), user.getId());

        logger.info("登录成功 - 用户名: {}, 生成token", user.getUsername());

        return new LoginResponse(token, user.getId(), user.getUsername(), user.getRole());
    }
    @PostMapping("/api/auth/register")
    public String register(@RequestBody RegisterRequest request) {
        if (userMapper.selectByUsername(request.username()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        User user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName());
        user.setPhone(request.phone());
        user.setRole("CLIENT");  // 默认客户角色
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userMapper.insertUser(user);
        return "注册成功";
    }

    record RegisterRequest(String username, String password, String realName, String phone) {}
}