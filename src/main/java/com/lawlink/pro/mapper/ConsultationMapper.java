package com.lawlink.pro.mapper;

import com.lawlink.pro.entity.Consultation;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface ConsultationMapper {

    // 管理员看所有
    @Select("SELECT c.*, uc.real_name AS clientName, ul.real_name AS lawyerName, cl.user_id AS clientUserId " +
            "FROM consultation c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user uc ON cl.user_id = uc.id " +
            "LEFT JOIN user ul ON c.lawyer_id = ul.id")
    List<Consultation> selectAll();

    // 律师只看自己会话
    @Select("SELECT c.*, uc.real_name AS clientName, ul.real_name AS lawyerName, cl.user_id AS clientUserId " +
            "FROM consultation c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user uc ON cl.user_id = uc.id " +
            "LEFT JOIN user ul ON c.lawyer_id = ul.id " +
            "WHERE c.lawyer_id = #{userId}")
    List<Consultation> selectByLawyerId(Long userId);

    // 客户只看自己会话
    @Select("SELECT c.*, uc.real_name AS clientName, ul.real_name AS lawyerName, cl.user_id AS clientUserId " +
            "FROM consultation c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user uc ON cl.user_id = uc.id " +
            "LEFT JOIN user ul ON c.lawyer_id = ul.id " +
            "WHERE cl.user_id = #{userId}")
    List<Consultation> selectByClientId(Long userId);

    @Insert("INSERT INTO consultation(client_id, lawyer_id, status, started_at) " +
            "VALUES((SELECT id FROM client WHERE user_id = #{clientUserId}), #{lawyerId}, #{status}, #{startedAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Consultation consultation);

    @Update("UPDATE consultation SET status = 'ENDED', ended_at = NOW() WHERE id = #{id}")
    int endConsultation(Long id);

    // 仪表盘统计方法
    @Select("SELECT COUNT(*) FROM consultation WHERE status = 'ONLINE'")
    int countActive();

    @Select("SELECT status, COUNT(*) as count FROM consultation GROUP BY status")
    List<Map<String, Object>> getConsultationStatusStats();

    // 根据ID查询单个咨询会话
    @Select("SELECT c.*, uc.real_name AS clientName, ul.real_name AS lawyerName, cl.user_id AS clientUserId " +
            "FROM consultation c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user uc ON cl.user_id = uc.id " +
            "LEFT JOIN user ul ON c.lawyer_id = ul.id " +
            "WHERE c.id = #{id}")
    Consultation selectById(Long id);
}