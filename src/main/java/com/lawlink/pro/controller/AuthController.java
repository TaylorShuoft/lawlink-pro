package com.lawlink.pro.controller;

import com.lawlink.pro.entity.Client;
import com.lawlink.pro.entity.User;
import com.lawlink.pro.mapper.ClientMapper;
import com.lawlink.pro.mapper.UserMapper;
import com.lawlink.pro.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ClientMapper clientMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    // 登录请求参数
    record LoginRequest(String username, String password) {}

    // 登录响应
    record LoginResponse(String token, Long userId, String username, String role) {}

    @PostMapping("/api/auth/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        logger.debug("登录请求 - 用户名: {}", request.username());

        User user = userMapper.selectByUsername(request.username());
        if (user == null) {
            logger.warn("登录失败：用户名不存在: {}", request.username());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名不存在");
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            logger.warn("密码校验失败 - 用户名: {}", request.username());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "密码错误");
        }

        if (user.getStatus() != 1) {
            logger.warn("账号已被禁用: {}", request.username());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已被禁用");
        }

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole(), user.getId());
        logger.info("登录成功 - 用户名: {}", user.getUsername());

        return new LoginResponse(token, user.getId(), user.getUsername(), user.getRole());
    }

    @PostMapping("/api/auth/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody RegisterRequest request) {
        // 入参校验
        if (request.username() == null || request.username().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名不能为空");
        }
        if (request.username().length() < 2 || request.username().length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名长度应为2-50个字符");
        }
        if (request.password() == null || request.password().length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码长度至少6位");
        }
        if (request.realName() != null && request.realName().length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "真实姓名长度不能超过50个字符");
        }
        if (request.phone() != null && !request.phone().isBlank()) {
            if (!PHONE_PATTERN.matcher(request.phone().trim()).matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "手机号格式不正确");
            }
            // 手机号唯一性（若业务要求）
            User existByPhone = userMapper.selectByPhone(request.phone().trim());
            if (existByPhone != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "该手机号已注册");
            }
        }

        if (userMapper.selectByUsername(request.username().trim()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        User user = new User();
        user.setUsername(request.username().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName() != null ? request.realName().trim() : null);
        user.setPhone(request.phone() != null ? request.phone().trim() : null);
        user.setRole("CLIENT");
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        userMapper.insertUser(user);
        Long newUserId = user.getId();
        if (newUserId == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "注册失败，请重试");
        }

        // 客户角色：同步创建 client 记录，便于发起咨询
        Client client = new Client();
        client.setUserId(newUserId);
        clientMapper.insert(client);

        return ResponseEntity.ok(Map.of("success", true, "message", "注册成功"));
    }

    record RegisterRequest(String username, String password, String realName, String phone) {}
}