package com.lawlink.pro.mapper;

import com.lawlink.pro.entity.ChatMessage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ChatMessageMapper {

    @Select("SELECT m.*, " +
            "CASE WHEN m.sender_id = 0 THEN '系统' " +
            "ELSE COALESCE(u.real_name, u.username, '未知用户') END AS senderName, " +
            "u.avatar AS senderAvatar " +
            "FROM chat_message m LEFT JOIN user u ON m.sender_id = u.id " +
            "WHERE m.consultation_id = #{consultationId} ORDER BY m.created_at")
    List<ChatMessage> selectByConsultationId(Long consultationId);

    @Select("SELECT m.*, " +
            "CASE WHEN m.sender_id = 0 THEN '系统' " +
            "ELSE COALESCE(u.real_name, u.username, '未知用户') END AS senderName, " +
            "u.avatar AS senderAvatar " +
            "FROM chat_message m LEFT JOIN user u ON m.sender_id = u.id " +
            "WHERE m.id = #{id}")
    ChatMessage selectById(Long id);

    @Insert("INSERT INTO chat_message(consultation_id, sender_id, receiver_id, content) " +
            "VALUES(#{consultationId}, #{senderId}, #{receiverId}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ChatMessage message);

    @Select("SELECT COUNT(*) FROM chat_message WHERE consultation_id = #{consultationId} " +
            "AND sender_id != #{userId} AND sender_id != 0 AND is_read = 0")
    int countUnreadByConsultation(@Param("consultationId") Long consultationId, @Param("userId") Long userId);

    @Update("UPDATE chat_message SET is_read = 1 WHERE consultation_id = #{consultationId} " +
            "AND receiver_id = #{userId} AND sender_id != 0")
    int markAsRead(@Param("consultationId") Long consultationId, @Param("userId") Long userId);
}