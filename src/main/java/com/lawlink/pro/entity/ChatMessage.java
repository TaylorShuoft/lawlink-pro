package com.lawlink.pro.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatMessage {
    private Long id;
    private Long consultationId;
    private Long senderId;
    private Long receiverId;
    private String content;
    private Integer isRead = 0;
    private LocalDateTime createdAt;

    // 关联显示
    private String senderName;
    private String senderAvatar;
}