package com.lawlink.pro.mapper;

import com.lawlink.pro.entity.Client;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ClientMapper {

    @Select("SELECT c.*, u.username, u.real_name, u.phone, u.email " +
            "FROM client c LEFT JOIN user u ON c.user_id = u.id")
    List<Client> selectAll();

    @Select("SELECT c.*, u.username, u.real_name, u.phone, u.email " +
            "FROM client c LEFT JOIN user u ON c.user_id = u.id WHERE c.id = #{id}")
    Client selectById(Long id);
    @Select("SELECT * FROM client WHERE user_id = #{userId}")
    Client selectByUserId(Long userId);

    @Insert("INSERT INTO client(user_id, gender, id_card, address, source, remark) " +
            "VALUES(#{userId}, #{gender}, #{idCard}, #{address}, #{source}, #{remark})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Client client);

    @Update("UPDATE client SET gender = #{gender}, id_card = #{idCard}, address = #{address}, " +
            "source = #{source}, remark = #{remark} WHERE id = #{id}")
    int update(Client client);

    @Delete("DELETE FROM client WHERE id = #{id}")
    int deleteById(Long id);

    // 仪表盘统计方法
    @Select("SELECT COUNT(*) FROM client")
    int countAll();
}