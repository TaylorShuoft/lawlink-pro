-- 文件附件表
CREATE TABLE IF NOT EXISTS file_attachment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    original_filename VARCHAR(255) NOT NULL COMMENT '原始文件名',
    stored_filename VARCHAR(255) NOT NULL COMMENT '存储文件名',
    file_size BIGINT NOT NULL COMMENT '文件大小(字节)',
    content_type VARCHAR(100) NOT NULL COMMENT '文件类型',
    uploader_id BIGINT NOT NULL COMMENT '上传者ID',
    uploader_role VARCHAR(20) NOT NULL COMMENT '上传者角色',
    consultation_id BIGINT COMMENT '关联的咨询ID',
    assigned_lawyer_id BIGINT COMMENT '指定给律师的ID',
    description TEXT COMMENT '文件描述',
    upload_time DATETIME NOT NULL COMMENT '上传时间',
    INDEX idx_uploader_id (uploader_id),
    INDEX idx_assigned_lawyer_id (assigned_lawyer_id),
    INDEX idx_consultation_id (consultation_id),
    INDEX idx_upload_time (upload_time)
) COMMENT '文件附件表';


