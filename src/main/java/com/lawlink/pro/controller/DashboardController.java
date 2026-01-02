package com.lawlink.pro.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.lawlink.pro.mapper.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private CasesMapper casesMapper;

    @Autowired
    private ConsultationMapper consultationMapper;

    @Autowired
    private ClientMapper clientMapper;

    @Autowired
    private UserMapper userMapper;

    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();

        // 从数据库获取真实统计数据
        int totalCases = casesMapper.countAll();
        int activeConsultations = consultationMapper.countActive();
        int totalClients = clientMapper.countAll();
        int totalLawyers = userMapper.countLawyers();

        stats.put("totalCases", totalCases);
        stats.put("activeConsultations", activeConsultations);
        stats.put("totalClients", totalClients);
        stats.put("totalLawyers", totalLawyers);

        return stats;
    }

    @GetMapping("/charts")
    public Map<String, Object> getChartsData() {
        Map<String, Object> charts = new HashMap<>();

        try {
            // 从数据库获取真实图表数据
            List<Map<String, Object>> caseStatusData = casesMapper.getCaseStatusStats();
            if (caseStatusData != null && !caseStatusData.isEmpty()) {
                // 确保count是数字类型
                for (Map<String, Object> item : caseStatusData) {
                    Object count = item.get("count");
                    if (count instanceof Number) {
                        item.put("count", ((Number) count).intValue());
                    }
                }
                charts.put("caseStatus", caseStatusData);
            } else {
                charts.put("caseStatus", new ArrayList<>());
            }

            List<Map<String, Object>> consultationStatusData = consultationMapper.getConsultationStatusStats();
            if (consultationStatusData != null && !consultationStatusData.isEmpty()) {
                // 确保count是数字类型
                for (Map<String, Object> item : consultationStatusData) {
                    Object count = item.get("count");
                    if (count instanceof Number) {
                        item.put("count", ((Number) count).intValue());
                    }
                }
                charts.put("consultationStatus", consultationStatusData);
            } else {
                charts.put("consultationStatus", new ArrayList<>());
            }

            List<Map<String, Object>> monthlyCases = casesMapper.getMonthlyCases();
            if (monthlyCases != null && !monthlyCases.isEmpty()) {
                // 确保count是数字类型
                for (Map<String, Object> item : monthlyCases) {
                    Object count = item.get("count");
                    if (count instanceof Number) {
                        item.put("count", ((Number) count).intValue());
                    }
                }
                charts.put("monthlyCases", monthlyCases);
            } else {
                charts.put("monthlyCases", new ArrayList<>());
            }

            List<Map<String, Object>> lawyerCases = casesMapper.getLawyerCasesStats();
            if (lawyerCases != null && !lawyerCases.isEmpty()) {
                // 确保caseCount是数字类型
                for (Map<String, Object> item : lawyerCases) {
                    Object caseCount = item.get("caseCount");
                    if (caseCount instanceof Number) {
                        item.put("caseCount", ((Number) caseCount).intValue());
                    }
                }
                charts.put("lawyerCases", lawyerCases);
            } else {
                charts.put("lawyerCases", new ArrayList<>());
            }
        } catch (Exception e) {
            // 如果查询失败，返回空列表
            charts.put("caseStatus", new ArrayList<>());
            charts.put("consultationStatus", new ArrayList<>());
            charts.put("monthlyCases", new ArrayList<>());
            charts.put("lawyerCases", new ArrayList<>());
        }

        return charts;
    }

    @GetMapping("/recent-activity")
    public List<Map<String, Object>> getRecentActivity() {
        try {
            // 从数据库获取最近的活动数据
            List<Map<String, Object>> activities = casesMapper.getRecentActivity();
            return activities != null ? activities : List.of();
        } catch (Exception e) {
            return List.of();
        }
    }
}
