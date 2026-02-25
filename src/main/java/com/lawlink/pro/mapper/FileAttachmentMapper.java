package com.lawlink.pro.mapper;

import com.lawlink.pro.entity.FileAttachment;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface FileAttachmentMapper {

    @Insert("INSERT INTO file_attachment(original_filename, stored_filename, file_size, content_type, " +
            "uploader_id, uploader_role, consultation_id, assigned_lawyer_id, description, upload_time) " +
            "VALUES(#{originalFilename}, #{storedFilename}, #{fileSize}, #{contentType}, " +
            "#{uploaderId}, #{uploaderRole}, #{consultationId}, #{assignedLawyerId}, #{description}, #{uploadTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(FileAttachment fileAttachment);

    @Select("SELECT * FROM file_attachment ORDER BY upload_time DESC")
    List<FileAttachment> selectAll();

    @Select("SELECT * FROM file_attachment WHERE uploader_id = #{uploaderId} ORDER BY upload_time DESC")
    List<FileAttachment> selectByUploaderId(Long uploaderId);

    @Select("SELECT * FROM file_attachment WHERE assigned_lawyer_id = #{lawyerId} ORDER BY upload_time DESC")
    List<FileAttachment> selectByAssignedLawyerId(Long lawyerId);

    @Select("SELECT * FROM file_attachment WHERE id = #{id}")
    FileAttachment selectById(Long id);

    @Delete("DELETE FROM file_attachment WHERE id = #{id}")
    int deleteById(Long id);
}


