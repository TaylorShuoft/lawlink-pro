package com.lawlink.pro.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CaseProgress {
    private Long id;
    private Long caseId;
    private String content;
    private Long createdBy;
    private LocalDateTime createdAt;

    // 关联显示
    private String createdByName;  // 创建人姓名
}