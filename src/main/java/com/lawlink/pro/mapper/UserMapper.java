package com.lawlink.pro.mapper;

import com.lawlink.pro.entity.User;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM `user`")
    List<User> selectAll();

    @Select("SELECT * FROM `user` WHERE id = #{id}")
    User selectById(Long id);

    @Select("SELECT * FROM `user` WHERE username = #{username}")
    User selectByUsername(String username);

    @Select("SELECT u.id, u.username, u.password, u.real_name, u.phone, u.email, u.role, u.avatar, u.status, u.created_at, u.updated_at, " +
            "COALESCE(COUNT(c.id), 0) AS caseCount " +
            "FROM user u " +
            "LEFT JOIN cases c ON u.id = c.lawyer_id AND c.status IN ('PENDING', 'PROCESSING') " +
            "WHERE u.role = 'LAWYER' " +
            "GROUP BY u.id")
    List<User> selectLawyersWithCaseCount();

    @Insert("INSERT INTO `user` (username, password, real_name, phone, email, role, avatar, status, created_at, updated_at) " +
            "VALUES (#{username}, #{password}, #{realName}, #{phone}, #{email}, #{role}, #{avatar}, #{status}, NOW(), NOW())")
    @org.apache.ibatis.annotations.Options(useGeneratedKeys = true, keyProperty = "id")
    int insertUser(User user);

    @Select("SELECT * FROM `user` WHERE phone = #{phone} LIMIT 1")
    User selectByPhone(String phone);

    @Update("UPDATE `user` SET username = #{username}, password = #{password}, real_name = #{realName}, " +
            "phone = #{phone}, email = #{email}, role = #{role}, avatar = #{avatar}, status = #{status}, updated_at = NOW() " +
            "WHERE id = #{id}")
    int updateUser(User user);

    @Update("UPDATE `user` SET avatar = #{avatar}, updated_at = NOW() WHERE id = #{id}")
    int updateAvatar(Long id, String avatar);

    @Delete("DELETE FROM `user` WHERE id = #{id}")
    int deleteById(Long id);

    // 仪表盘统计方法
    @Select("SELECT COUNT(*) FROM user WHERE role = 'LAWYER'")
    int countLawyers();

}