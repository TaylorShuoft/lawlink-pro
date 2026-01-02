package com.lawlink.pro.config;

import com.lawlink.pro.utils.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.filter.OncePerRequestFilter;
import io.jsonwebtoken.Claims;
import jakarta.annotation.PostConstruct;
import java.util.Collections;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger logger = LoggerFactory.getLogger(SecurityConfig.class);

    @Autowired
    private JwtUtil jwtUtil;

    // 静态JwtUtil实例，用于静态方法
    private static JwtUtil staticJwtUtil;

    // 用户信息类
    public static class UserInfo {
        private Long userId;
        private String username;
        private String role;

        public UserInfo(Long userId, String username, String role) {
            this.userId = userId;
            this.username = username;
            this.role = role;
        }

        public Long getUserId() { return userId; }
        public String getUsername() { return username; }
        public String getRole() { return role; }
    }

    @PostConstruct
    public void init() {
        staticJwtUtil = jwtUtil;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(request -> {
                    CorsConfiguration config = new CorsConfiguration();
                    config.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:5174"));
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
                    config.setAllowedHeaders(List.of("*"));
                    config.setExposedHeaders(List.of("*"));
                    config.setAllowCredentials(true);
                    config.setMaxAge(3600L);
                    return config;
                }))
                .authorizeHttpRequests(authz -> authz
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                        .requestMatchers("/api/consultation/start").permitAll()  // 允许发起咨询
                        .requestMatchers("/api/user/lawyers").permitAll()  // 允许获取律师列表
                        .requestMatchers("/api/user/avatar/**").permitAll()  // 允许获取头像（公开访问）
                        .requestMatchers("/ws/**").permitAll()  // WebSocket
                        .requestMatchers("/api/files/**").authenticated()  // 文件API需要登录
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            // 所有未认证的请求都返回401
                            logger.warn("AuthenticationEntryPoint被触发: " + request.getRequestURI() + ", 原因: " + authException.getMessage());
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"请先登录\"}");
                            response.getWriter().flush();
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            // 已认证但无权限的请求返回403
                            logger.warn("AccessDeniedHandler被触发: " + request.getRequestURI() + ", 原因: " + accessDeniedException.getMessage());
                            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                            logger.warn("当前认证信息: " + (auth != null ? auth.getName() : "null"));
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"权限不足\"}");
                            response.getWriter().flush();
                        })
                )
                .addFilterBefore(jwtFilter(), UsernamePasswordAuthenticationFilter.class)
                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable());

        return http.build();
    }

    @Bean
    public OncePerRequestFilter jwtFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws java.io.IOException, jakarta.servlet.ServletException {
                String requestURI = request.getRequestURI();

                // 对于permitAll的端点，不进行JWT验证
                if (requestURI.startsWith("/api/consultation/start") ||
                    requestURI.startsWith("/api/auth/") ||
                    requestURI.startsWith("/api/user/lawyers") ||
                    requestURI.startsWith("/api/user/avatar/") ||
                    requestURI.startsWith("/ws/")) {
                    chain.doFilter(request, response);
                    return;
                }

                // 对于其他所有端点，需要JWT验证
                String header = request.getHeader("Authorization");
                logger.info("=== JWT过滤器处理请求 ===");
                logger.info("URI: " + requestURI);
                logger.info("Method: " + request.getMethod());
                logger.info("Authorization header: " + (header != null ? "存在" : "不存在"));
                if (header != null) {
                    logger.info("Header内容: " + (header.length() > 50 ? header.substring(0, 50) + "..." : header));
                }
                
                if (header != null && header.startsWith("Bearer ")) {
                    String token = header.substring(7);
                    logger.info("验证Token，URI: " + requestURI + ", Token长度: " + token.length() + ", Token前10字符: " + (token.length() > 10 ? token.substring(0, 10) : token));
                    try {
                        if (staticJwtUtil != null) {
                            Claims claims = staticJwtUtil.extractAllClaims(token);
                            String username = claims.getSubject();
                            String role = claims.get("role", String.class);

                            if (username != null) {
                                Long userId = claims.get("userId", Long.class);
                                if (userId == null) {
                                    logger.warn("Token中缺少userId: " + requestURI);
                                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                                    response.setContentType("application/json;charset=UTF-8");
                                    response.getWriter().write("{\"message\":\"Token中缺少用户信息，请重新登录\"}");
                                    response.getWriter().flush();
                                    return;
                                }
                                UserInfo userInfo = new UserInfo(userId, username, role);
                                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                                        userInfo, token, Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role)));
                                SecurityContextHolder.getContext().setAuthentication(authToken);
                                logger.debug("Token验证成功: userId=" + userId + ", username=" + username);
                                // 认证成功，继续处理请求
                                chain.doFilter(request, response);
                                return;
                            } else {
                                logger.warn("Token中缺少username: " + requestURI);
                                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                                response.setContentType("application/json;charset=UTF-8");
                                response.getWriter().write("{\"message\":\"Token中缺少用户信息，请重新登录\"}");
                                response.getWriter().flush();
                                return;
                            }
                        } else {
                            logger.error("JwtUtil未初始化: " + requestURI);
                            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                            response.setContentType("application/json;charset=UTF-8");
                            response.getWriter().write("{\"message\":\"服务器配置错误\"}");
                            response.getWriter().flush();
                            return;
                        }
                    } catch (io.jsonwebtoken.ExpiredJwtException e) {
                        // token过期
                        SecurityContextHolder.clearContext();
                        logger.warn("Token已过期: " + requestURI);
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"message\":\"Token已过期，请重新登录\"}");
                        response.getWriter().flush();
                        logger.info("已返回401响应: Token已过期");
                        return;
                    } catch (io.jsonwebtoken.security.SignatureException | io.jsonwebtoken.MalformedJwtException | io.jsonwebtoken.UnsupportedJwtException e) {
                        // token签名无效、格式错误或不受支持（可能是密钥不匹配或token格式错误）
                        SecurityContextHolder.clearContext();
                        logger.error("Token无效: " + requestURI + ", 错误类型: " + e.getClass().getSimpleName() + ", 错误信息: " + e.getMessage());
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"message\":\"Token无效，请重新登录\"}");
                        response.getWriter().flush();
                        logger.info("已返回401响应: Token无效");
                        return;
                    } catch (io.jsonwebtoken.security.SecurityException e) {
                        // JWT安全异常
                        SecurityContextHolder.clearContext();
                        logger.error("JWT安全异常: " + requestURI + ", 错误: " + e.getMessage());
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"message\":\"Token验证失败，请重新登录\"}");
                        response.getWriter().flush();
                        logger.info("已返回401响应: JWT安全异常");
                        return;
                    } catch (Exception e) {
                        // token无效或其他错误，清除认证上下文
                        SecurityContextHolder.clearContext();
                        String errorMsg = e.getMessage();
                        String errorType = e.getClass().getSimpleName();
                        logger.error("JWT验证失败: " + requestURI + ", 错误类型: " + errorType + ", 错误信息: " + errorMsg);
                        // 所有token相关的错误都返回401
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.setContentType("application/json;charset=UTF-8");
                        String message = (errorMsg != null && errorMsg.contains("userId")) 
                            ? "{\"message\":\"Token中缺少用户信息，请重新登录\"}"
                            : "{\"message\":\"Token验证失败，请重新登录\"}";
                        response.getWriter().write(message);
                        response.getWriter().flush();
                        logger.info("已返回401响应: " + errorType);
                        return;
                    }
                } else {
                    logger.warn("请求缺少Authorization header或格式不正确: " + requestURI + ", Header: " + (header != null ? "存在但格式错误" : "不存在"));
                    // 没有Authorization header，返回401
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"message\":\"请先登录\"}");
                    response.getWriter().flush();
                    logger.info("已返回401响应: 缺少Authorization header");
                    return;
                }
            }
        };
    }

    // 静态方法，直接调用
    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserInfo) {
            UserInfo userInfo = (UserInfo) authentication.getPrincipal();
            return userInfo.getUserId();
        }
        return null;
    }

    public static String getCurrentUserRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserInfo) {
            UserInfo userInfo = (UserInfo) authentication.getPrincipal();
            return userInfo.getRole();
        }
        return null;
    }
}