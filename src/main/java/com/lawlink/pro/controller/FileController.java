package com.lawlink.pro.controller;

import com.lawlink.pro.config.SecurityConfig;
import com.lawlink.pro.entity.FileAttachment;
import com.lawlink.pro.mapper.FileAttachmentMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final Logger logger = LoggerFactory.getLogger(FileController.class);

    @Autowired
    private FileAttachmentMapper fileAttachmentMapper;

    // 文件存储路径
    private final Path fileStorageLocation;

    public FileController() {
        // 使用系统临时目录或项目目录下的uploads文件夹
        String uploadDir = System.getProperty("user.dir") + "/uploads";
        this.fileStorageLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        
        try {
            Files.createDirectories(this.fileStorageLocation);
            logger.info("文件存储目录已创建: {}", this.fileStorageLocation);
        } catch (Exception ex) {
            logger.error("无法创建文件存储目录: {}", this.fileStorageLocation, ex);
            throw new RuntimeException("Could not create the directory where the uploaded files will be stored.", ex);
        }
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "consultationId", required = false) Long consultationId,
            @RequestParam(value = "lawyerId", required = false) Long lawyerId,
            @RequestParam(value = "description", required = false) String description) {

        Long currentUserId = SecurityConfig.getCurrentUserId();
        String currentUserRole = SecurityConfig.getCurrentUserRole();

        if (currentUserId == null) {
            return ResponseEntity.badRequest().body("用户未登录");
        }

        // 验证文件
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("请选择要上传的文件");
        }

        // 检查文件大小 (限制为10MB)
        if (file.getSize() > 10 * 1024 * 1024) {
            return ResponseEntity.badRequest().body("文件大小不能超过10MB");
        }

        // 检查文件类型
        String contentType = file.getContentType();
        if (contentType == null) {
            return ResponseEntity.badRequest().body("无法识别文件类型");
        }
        
        // 允许的文件类型：图片、PDF、Word文档
        boolean isAllowedType = contentType.startsWith("image/") ||
            contentType.equals("application/pdf") ||
            contentType.equals("application/msword") ||
            contentType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        
        if (!isAllowedType) {
            return ResponseEntity.badRequest().body("只允许上传图片、PDF和Word文档");
        }

        try {
            // 生成唯一文件名
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || originalFilename.isEmpty()) {
                return ResponseEntity.badRequest().body("文件名不能为空");
            }
            
            // 安全地提取文件扩展名
            String fileExtension = "";
            int lastDotIndex = originalFilename.lastIndexOf(".");
            if (lastDotIndex > 0 && lastDotIndex < originalFilename.length() - 1) {
                fileExtension = originalFilename.substring(lastDotIndex);
            }
            String uniqueFilename = UUID.randomUUID().toString() + fileExtension;

            // 保存文件到磁盘
            Path targetLocation = this.fileStorageLocation.resolve(uniqueFilename).normalize();
            
            // 安全检查：确保目标文件在存储目录内（防止路径遍历攻击）
            if (!targetLocation.startsWith(this.fileStorageLocation)) {
                return ResponseEntity.badRequest().body("无效的文件路径");
            }
            
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            logger.info("文件已保存到: {}", targetLocation);

            // 保存文件信息到数据库
            FileAttachment fileAttachment = new FileAttachment();
            fileAttachment.setOriginalFilename(originalFilename);
            fileAttachment.setStoredFilename(uniqueFilename);
            fileAttachment.setFileSize(file.getSize());
            fileAttachment.setContentType(contentType);
            fileAttachment.setUploaderId(currentUserId);
            fileAttachment.setUploaderRole(currentUserRole);

            if (consultationId != null) {
                fileAttachment.setConsultationId(consultationId);
            }

            if (lawyerId != null) {
                fileAttachment.setAssignedLawyerId(lawyerId);
            }

            if (description != null && !description.trim().isEmpty()) {
                fileAttachment.setDescription(description.trim());
            }

            fileAttachment.setUploadTime(LocalDateTime.now());

            int insertResult = fileAttachmentMapper.insert(fileAttachment);
            
            if (insertResult <= 0) {
                // 如果数据库插入失败，删除已保存的文件
                Files.deleteIfExists(targetLocation);
                logger.error("数据库插入失败，已删除文件: {}", targetLocation);
                return ResponseEntity.internalServerError().body("文件信息保存失败");
            }

            logger.info("文件上传成功: {} (ID: {})", originalFilename, fileAttachment.getId());
            return ResponseEntity.ok(fileAttachment);

        } catch (IOException ex) {
            logger.error("文件上传失败", ex);
            return ResponseEntity.internalServerError().body("文件上传失败: " + ex.getMessage());
        } catch (Exception ex) {
            logger.error("文件上传过程中发生未知错误", ex);
            return ResponseEntity.internalServerError().body("文件上传失败: " + ex.getMessage());
        }
    }

    @GetMapping("/list")
    public ResponseEntity<List<FileAttachment>> getFileList() {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        String currentUserRole = SecurityConfig.getCurrentUserRole();

        if (currentUserId == null) {
            return ResponseEntity.badRequest().build();
        }

        List<FileAttachment> files;

        if ("ADMIN".equals(currentUserRole)) {
            // 管理员可以查看所有文件
            files = fileAttachmentMapper.selectAll();
        } else if ("LAWYER".equals(currentUserRole)) {
            // 律师只能查看指定给自己的文件
            files = fileAttachmentMapper.selectByAssignedLawyerId(currentUserId);
        } else if ("CLIENT".equals(currentUserRole)) {
            // 客户只能查看自己上传的文件
            files = fileAttachmentMapper.selectByUploaderId(currentUserId);
        } else {
            files = List.of();
        }

        return ResponseEntity.ok(files);
    }

    @GetMapping("/download/{fileId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long fileId) {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        String currentUserRole = SecurityConfig.getCurrentUserRole();

        if (currentUserId == null) {
            return ResponseEntity.badRequest().build();
        }

        FileAttachment fileAttachment = fileAttachmentMapper.selectById(fileId);
        if (fileAttachment == null) {
            return ResponseEntity.notFound().build();
        }

        // 权限检查
        boolean hasPermission = false;
        if ("ADMIN".equals(currentUserRole)) {
            hasPermission = true;
        } else if ("LAWYER".equals(currentUserRole)) {
            hasPermission = fileAttachment.getAssignedLawyerId() != null &&
                           fileAttachment.getAssignedLawyerId().equals(currentUserId);
        } else if ("CLIENT".equals(currentUserRole)) {
            hasPermission = fileAttachment.getUploaderId().equals(currentUserId);
        }

        if (!hasPermission) {
            return ResponseEntity.status(403).build();
        }

        try {
            Path filePath = this.fileStorageLocation.resolve(fileAttachment.getStoredFilename()).normalize();
            
            // 安全检查：确保文件路径在存储目录内（防止路径遍历攻击）
            if (!filePath.startsWith(this.fileStorageLocation)) {
                logger.warn("尝试访问存储目录外的文件: {}", filePath);
                return ResponseEntity.status(403).build();
            }
            
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                return ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(fileAttachment.getContentType()))
                        .header(HttpHeaders.CONTENT_DISPOSITION,
                                "attachment; filename=\"" + fileAttachment.getOriginalFilename() + "\"")
                        .body(resource);
            } else {
                logger.warn("文件不存在或不可读: {}", filePath);
                return ResponseEntity.notFound().build();
            }
        } catch (Exception ex) {
            logger.error("文件下载失败", ex);
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/{fileId}")
    public ResponseEntity<?> deleteFile(@PathVariable Long fileId) {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        String currentUserRole = SecurityConfig.getCurrentUserRole();

        if (currentUserId == null) {
            return ResponseEntity.badRequest().body("用户未登录");
        }

        FileAttachment fileAttachment = fileAttachmentMapper.selectById(fileId);
        if (fileAttachment == null) {
            return ResponseEntity.notFound().build();
        }

        // 权限检查：只有上传者或管理员可以删除
        boolean hasPermission = false;
        if ("ADMIN".equals(currentUserRole)) {
            hasPermission = true;
        } else {
            hasPermission = fileAttachment.getUploaderId().equals(currentUserId);
        }

        if (!hasPermission) {
            return ResponseEntity.status(403).body("无权删除此文件");
        }

        try {
            // 删除物理文件
            Path filePath = this.fileStorageLocation.resolve(fileAttachment.getStoredFilename()).normalize();
            
            // 安全检查：确保文件路径在存储目录内（防止路径遍历攻击）
            if (!filePath.startsWith(this.fileStorageLocation)) {
                logger.warn("尝试删除存储目录外的文件: {}", filePath);
                return ResponseEntity.status(403).body("无效的文件路径");
            }
            
            boolean fileDeleted = Files.deleteIfExists(filePath);
            if (fileDeleted) {
                logger.info("物理文件已删除: {}", filePath);
            } else {
                logger.warn("物理文件不存在: {}", filePath);
            }

            // 删除数据库记录
            int deleteResult = fileAttachmentMapper.deleteById(fileId);
            if (deleteResult > 0) {
                logger.info("数据库记录已删除: fileId={}", fileId);
                return ResponseEntity.ok().body("文件删除成功");
            } else {
                logger.warn("数据库记录删除失败: fileId={}", fileId);
                return ResponseEntity.internalServerError().body("文件记录删除失败");
            }

        } catch (Exception ex) {
            logger.error("文件删除失败", ex);
            return ResponseEntity.internalServerError().body("文件删除失败: " + ex.getMessage());
        }
    }
}
