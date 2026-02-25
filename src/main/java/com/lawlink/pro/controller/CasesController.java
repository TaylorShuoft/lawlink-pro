package com.lawlink.pro.controller;

import com.lawlink.pro.entity.CaseProgress;
import com.lawlink.pro.entity.Cases;
import com.lawlink.pro.entity.Client;
import com.lawlink.pro.entity.User;
import com.lawlink.pro.mapper.CaseProgressMapper;
import com.lawlink.pro.mapper.CasesMapper;
import com.lawlink.pro.mapper.ClientMapper;
import com.lawlink.pro.mapper.UserMapper;
import com.lawlink.pro.config.SecurityConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/cases")
public class CasesController {

    private static final Logger logger = LoggerFactory.getLogger(CasesController.class);

    @Autowired
    private CasesMapper casesMapper;

    @Autowired
    private CaseProgressMapper progressMapper;

    @Autowired
    private ClientMapper clientMapper;

    @Autowired
    private UserMapper userMapper;

    @GetMapping("/list")
    public List<Cases> list() {
        Long userId = SecurityConfig.getCurrentUserId();  // 调用静态方法
        String role = SecurityConfig.getCurrentUserRole();

        logger.debug("案件列表 - userId: {}, role: {}", userId, role);

        if (userId == null || role == null) {
            return List.of();
        }

        if ("ADMIN".equals(role)) {
            return casesMapper.selectAll();
        } else if ("LAWYER".equals(role)) {
            return casesMapper.selectByLawyerId(userId);
        } else if ("CLIENT".equals(role)) {
            return casesMapper.selectByClientId(userId);
        }
        return List.of();
    }

    // 其他方法保持不变
    @GetMapping("/{id}")
    public Cases get(@PathVariable Long id) {
        Cases cases = casesMapper.selectById(id);
        if (cases != null) {
            cases.setProgressList(progressMapper.selectByCaseId(id));
        }
        return cases;
    }

    @PostMapping
    public String add(@RequestBody Cases cases) {
        Long currentUserId = SecurityConfig.getCurrentUserId();
        String role = SecurityConfig.getCurrentUserRole();
        if (currentUserId == null || role == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        if (!"ADMIN".equals(role) && !"LAWYER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或律师可创建案件");
        }
        if ("LAWYER".equals(role) && !currentUserId.equals(cases.getLawyerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "律师只能为自己创建案件");
        }
        if (cases.getClientId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择客户");
        }
        Client client = clientMapper.selectById(cases.getClientId());
        if (client == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "所选客户不存在");
        }
        if (cases.getLawyerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择律师");
        }
        User lawyer = userMapper.selectById(cases.getLawyerId());
        if (lawyer == null || !"LAWYER".equals(lawyer.getRole())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "所选律师不存在或无效");
        }

        casesMapper.insert(cases);
        return "success";
    }

    @PutMapping
    public String update(@RequestBody Cases cases) {
        casesMapper.update(cases);
        return "success";
    }

    @DeleteMapping("/{id}")
    public String delete(@PathVariable Long id) {
        casesMapper.deleteById(id);
        return "success";
    }

    @PostMapping("/progress")
    public String addProgress(@RequestBody CaseProgress progress) {
        progressMapper.insert(progress);
        return "success";
    }
}