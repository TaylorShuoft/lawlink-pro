package com.lawlink.pro.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileAttachment {
    private Long id;
    private String originalFilename;
    private String storedFilename;
    private Long fileSize;
    private String contentType;
    private Long uploaderId;
    private String uploaderRole;
    private Long consultationId;
    private Long assignedLawyerId;
    private String description;
    private LocalDateTime uploadTime;
}
