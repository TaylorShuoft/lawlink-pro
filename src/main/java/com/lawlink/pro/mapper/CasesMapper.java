package com.lawlink.pro.mapper;

import com.lawlink.pro.entity.Cases;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface CasesMapper {

    // 管理员看所有
    @Select("SELECT c.*, u.real_name AS clientName, lw.real_name AS lawyerName " +
            "FROM cases c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user u ON cl.user_id = u.id " +
            "LEFT JOIN user lw ON c.lawyer_id = lw.id")
    List<Cases> selectAll();

    // 律师只看自己负责的案件
    @Select("SELECT c.*, u.real_name AS clientName, lw.real_name AS lawyerName " +
            "FROM cases c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user u ON cl.user_id = u.id " +
            "LEFT JOIN user lw ON c.lawyer_id = lw.id " +
            "WHERE c.lawyer_id = #{userId}")
    List<Cases> selectByLawyerId(Long userId);

    // 客户只看自己参与的案件
    @Select("SELECT c.*, u.real_name AS clientName, lw.real_name AS lawyerName " +
            "FROM cases c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user u ON cl.user_id = u.id " +
            "LEFT JOIN user lw ON c.lawyer_id = lw.id " +
            "WHERE cl.user_id = #{userId}")
    List<Cases> selectByClientId(Long userId);

    @Select("SELECT c.*, u.real_name AS clientName, lw.real_name AS lawyerName " +
            "FROM cases c " +
            "LEFT JOIN client cl ON c.client_id = cl.id " +
            "LEFT JOIN user u ON cl.user_id = u.id " +
            "LEFT JOIN user lw ON c.lawyer_id = lw.id " +
            "WHERE c.id = #{id}")
    Cases selectById(Long id);

    @Insert("INSERT INTO cases(case_no, title, type, client_id, lawyer_id, status, amount, description) " +
            "VALUES(#{caseNo}, #{title}, #{type}, #{clientId}, #{lawyerId}, #{status}, #{amount}, #{description})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Cases cases);

    @Update("UPDATE cases SET case_no = #{caseNo}, title = #{title}, type = #{type}, " +
            "client_id = #{clientId}, lawyer_id = #{lawyerId}, status = #{status}, amount = #{amount}, " +
            "description = #{description} WHERE id = #{id}")
    int update(Cases cases);

    @Delete("DELETE FROM cases WHERE id = #{id}")
    int deleteById(Long id);

    // 仪表盘统计方法
    @Select("SELECT COUNT(*) FROM cases")
    int countAll();

    @Select("SELECT status, COUNT(*) as count FROM cases GROUP BY status")
    List<Map<String, Object>> getCaseStatusStats();

    @Select("SELECT DATE_FORMAT(created_at, '%Y-%m') as month, COUNT(*) as count " +
            "FROM cases " +
            "WHERE created_at IS NOT NULL " +
            "GROUP BY DATE_FORMAT(created_at, '%Y-%m') " +
            "ORDER BY month DESC LIMIT 12")
    List<Map<String, Object>> getMonthlyCases();

    @Select("SELECT COALESCE(u.real_name, u.username, '未知律师') as lawyerName, COUNT(c.id) as caseCount " +
            "FROM user u " +
            "LEFT JOIN cases c ON u.id = c.lawyer_id " +
            "WHERE u.role = 'LAWYER' " +
            "GROUP BY u.id, u.real_name, u.username " +
            "HAVING COUNT(c.id) > 0 " +
            "ORDER BY caseCount DESC")
    List<Map<String, Object>> getLawyerCasesStats();

    @Select("SELECT '案件创建' as type, COALESCE(c.title, '无标题案件') as description, c.created_at as time " +
            "FROM cases c " +
            "WHERE c.created_at IS NOT NULL " +
            "ORDER BY c.created_at DESC LIMIT 10")
    List<Map<String, Object>> getRecentActivity();
}