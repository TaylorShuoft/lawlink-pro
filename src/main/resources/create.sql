




USE hexinyi;

-- ========================================
-- 1. 用户表（律师、客户、管理员）
-- ========================================
CREATE TABLE `user` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    real_name VARCHAR(50),
    phone VARCHAR(20) UNIQUE,
    email VARCHAR(100),
    role ENUM('ADMIN','LAWYER','CLIENT') NOT NULL DEFAULT 'CLIENT',
    avatar VARCHAR(255),
    status TINYINT DEFAULT 1 COMMENT '1正常 0禁用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================================
-- 2. 客户扩展表（一对一）
-- ========================================
CREATE TABLE client (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    gender ENUM('MALE','FEMALE','OTHER'),
    id_card VARCHAR(20),
    address VARCHAR(255),
    source VARCHAR(50) COMMENT '客户来源',
    remark TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES `user`(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================================
-- 3. 案件表
-- ========================================
CREATE TABLE cases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_no VARCHAR(30) UNIQUE NOT NULL COMMENT '案件编号，如 202501001',
    title VARCHAR(200) NOT NULL,
    type VARCHAR(50),
    client_id BIGINT NOT NULL,
    lawyer_id BIGINT NOT NULL,
    status ENUM('PENDING','PROCESSING','CLOSED','ARCHIVED') DEFAULT 'PENDING',
    amount DECIMAL(12,2),
    description TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (client_id) REFERENCES client(id) ON DELETE CASCADE,
    FOREIGN KEY (lawyer_id) REFERENCES `user`(id) ON DELETE CASCADE,
    INDEX idx_case_no (case_no),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================================
-- 4. 案件进度时间线
-- ========================================
CREATE TABLE case_progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    case_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (case_id) REFERENCES cases(id) ON DELETE CASCADE,
    FOREIGN KEY (created_by) REFERENCES `user`(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================================
-- 5. 在线咨询会话表
-- ========================================
CREATE TABLE consultation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    lawyer_id BIGINT,
    status ENUM('ONLINE','ENDED') DEFAULT 'ONLINE',
    started_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    ended_at DATETIME NULL,
    FOREIGN KEY (client_id) REFERENCES client(id) ON DELETE CASCADE,
    FOREIGN KEY (lawyer_id) REFERENCES `user`(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================================
-- 6. 聊天消息表
-- ========================================
CREATE TABLE chat_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    consultation_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    is_read TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (consultation_id) REFERENCES consultation(id) ON DELETE CASCADE,
    FOREIGN KEY (sender_id) REFERENCES `user`(id),
    FOREIGN KEY (receiver_id) REFERENCES `user`(id),
    INDEX idx_consultation (consultation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ========================================
-- 7. 文件附件表（文件上传功能）
-- ========================================
CREATE TABLE file_attachment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件附件表';

-- ========================================
-- 8. 操作日志（加分神器）
-- ========================================
CREATE TABLE operation_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    username VARCHAR(50),
    operation VARCHAR(100),
    method VARCHAR(20),
    params TEXT,
    ip VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 注意：管理员账号由 DataInitializer 自动创建
-- 默认账号：admin 密码：admin123（已使用BCrypt加密）
-- 如果需要手动创建，请使用BCrypt加密后的密码







