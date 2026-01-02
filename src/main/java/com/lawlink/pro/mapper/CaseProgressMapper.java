package com.lawlink.pro.mapper;

import com.lawlink.pro.entity.CaseProgress;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CaseProgressMapper {

    @Select("SELECT p.*, u.real_name AS createdByName " +
            "FROM case_progress p LEFT JOIN user u ON p.created_by = u.id " +
            "WHERE p.case_id = #{caseId} ORDER BY p.created_at DESC")
    List<CaseProgress> selectByCaseId(Long caseId);

    @Insert("INSERT INTO case_progress(case_id, content, created_by) " +
            "VALUES(#{caseId}, #{content}, #{createdBy})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(CaseProgress progress);
}