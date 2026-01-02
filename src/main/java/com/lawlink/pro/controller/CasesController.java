package com.lawlink.pro.controller;

import com.lawlink.pro.entity.CaseProgress;
import com.lawlink.pro.entity.Cases;
import com.lawlink.pro.mapper.CaseProgressMapper;
import com.lawlink.pro.mapper.CasesMapper;
import com.lawlink.pro.config.SecurityConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cases")
public class CasesController {

    private static final Logger logger = LoggerFactory.getLogger(CasesController.class);

    @Autowired
    private CasesMapper casesMapper;

    @Autowired
    private CaseProgressMapper progressMapper;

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