package com.lawlink.pro.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Cases {
    private Long id;
    private String caseNo;
    private String title;
    private String type;
    private Long clientId;
    private Long lawyerId;
    private String status;  // PENDING/PROCESSING/CLOSED/ARCHIVED
    private BigDecimal amount;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 关联显示
    private String clientName;
    private String lawyerName;

    // 进度时间线（一对多）
    private List<CaseProgress> progressList;
}