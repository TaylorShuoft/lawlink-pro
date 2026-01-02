package com.lawlink.pro.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    // 固定密钥（生产环境建议从配置文件读取，至少64字符）
    // 使用固定密钥确保应用重启后token仍然有效
    private static final String SECRET_STRING = "lawlink-pro-jwt-secret-key-2024-this-is-a-very-long-secret-key-for-jwt-token-generation-and-validation";
    private final SecretKey key;

    // token过期时间：24小时
    private final long expiration = 1000 * 60 * 60 * 24;

    public JwtUtil() {
        // 使用固定密钥，确保应用重启后token仍然有效
        byte[] keyBytes = SECRET_STRING.getBytes(StandardCharsets.UTF_8);
        // HS512需要至少64字节的密钥
        if (keyBytes.length < 64) {
            // 如果密钥太短，重复填充到64字节
            byte[] paddedKey = new byte[64];
            System.arraycopy(keyBytes, 0, paddedKey, 0, Math.min(keyBytes.length, 64));
            for (int i = keyBytes.length; i < 64; i++) {
                paddedKey[i] = keyBytes[i % keyBytes.length];
            }
            keyBytes = paddedKey;
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    // 生成token
    public String generateToken(String username, String role, Long userId) {
        return Jwts.builder()
                .setSubject(username)
                .claim("role", role)
                .claim("userId", userId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }

    // 解析所有claims
    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    // 提取用户名
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    // 提取角色
    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }

    // 提取用户ID
    public Long extractUserId(String token) {
        return extractAllClaims(token).get("userId", Long.class);
    }

    // 校验token是否过期
    public boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }

    // 校验token是否有效
    public boolean validateToken(String token, String username) {
        return (username.equals(extractUsername(token)) && !isTokenExpired(token));
    }
}