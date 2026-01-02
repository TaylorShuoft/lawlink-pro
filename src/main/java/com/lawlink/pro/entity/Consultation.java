package com.lawlink.pro.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Consultation {
    private Long id;
    private Long clientId;      // Client表ID
    private Long lawyerId;      // 律师用户ID
    private String status;      // ONLINE / ENDED
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;

    // 关联显示
    private String clientName;
    private String lawyerName;
    private Long clientUserId;  // 客户用户ID
}