package com.lawlink.pro.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Client {
    private Long id;
    private Long userId;  // 关联user.id
    private String gender;
    private String idCard;
    private String address;
    private String source;
    private String remark;
    private LocalDateTime createdAt;

    // 方便前端显示
    private String username;
    private String realName;
    private String phone;
    private String email;
}