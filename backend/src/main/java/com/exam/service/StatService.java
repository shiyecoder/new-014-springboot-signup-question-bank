package com.exam.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计看板：一次性返回 KPI + 6 组图表数据，前端整页一屏渲染（需求硬性要求 2）。
 * 图表依次为：近 6 期报名与通过、报名状态分布、各工种通过率、近 7 日练习量、审核时效、薄弱知识点。
 */
@Service
public class StatService {

    private final JdbcTemplate jdbc;

    public StatService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> dashboard() {
        Map<String, Object> data = new HashMap<>();
        data.put("kpi", kpi());
        data.put("monthly", monthly());
        data.put("statusDist", statusDist());
        data.put("jobPassRate", jobPassRate());
        data.put("practiceTrend", practiceTrend());
        data.put("auditSla", auditSla());
        data.put("weakPoints", weakPoints());
        return data;
    }

    private Map<String, Object> kpi() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("registrations", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0", Long.class));
        m.put("pendingAudit", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_status = 0", Long.class));
        m.put("paid", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND pay_status = 1", Long.class));
        m.put("plans", jdbc.queryForObject(
                "SELECT COUNT(*) FROM exam_plan WHERE deleted = 0", Long.class));
        m.put("questions", jdbc.queryForObject(
                "SELECT COUNT(*) FROM question WHERE deleted = 0", Long.class));
        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM score WHERE deleted = 0 AND review_status = 1", Long.class);
        Long passed = jdbc.queryForObject(
                "SELECT COUNT(*) FROM score WHERE deleted = 0 AND review_status = 1 AND passed = 1", Long.class);
        double rate = (total == null || total == 0) ? 0 : Math.round(passed * 1000.0 / total) / 10.0;
        m.put("passRate", rate);
        m.put("scorePublished", total);
        Long regs = (Long) m.get("registrations");
        Long paidCount = (Long) m.get("paid");
        m.put("payRate", (regs == null || regs == 0) ? 0
                : Math.round(paidCount * 1000.0 / regs) / 10.0);
        return m;
    }

    /** 近 6 个月报名量与实际参考人数（成绩已发布） */
    private List<Map<String, Object>> monthly() {
        return jdbc.queryForList(
                "SELECT DATE_FORMAT(r.create_time,'%Y-%m') AS month, COUNT(*) AS total,"
                        + " SUM(CASE WHEN s.review_status = 1 THEN 1 ELSE 0 END) AS scored"
                        + " FROM registration r LEFT JOIN score s ON s.registration_id = r.id AND s.deleted = 0"
                        + " WHERE r.deleted = 0 AND r.create_time >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH)"
                        + " GROUP BY DATE_FORMAT(r.create_time,'%Y-%m') ORDER BY month");
    }

    /** 报名状态分布：已缴费 / 待缴费 / 待审核 / 已退回 */
    private List<Map<String, Object>> statusDist() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(item("已缴费", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND pay_status = 1", Long.class)));
        list.add(item("待缴费", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND pay_status = 0 AND audit_status = 1", Long.class)));
        list.add(item("待审核", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_status = 0", Long.class)));
        list.add(item("已退回", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_status = 2", Long.class)));
        return list;
    }

    private Map<String, Object> item(String name, Long value) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("value", value == null ? 0 : value);
        return m;
    }

    private List<Map<String, Object>> jobPassRate() {
        return jdbc.queryForList(
                "SELECT p.job_type AS jobType, COUNT(s.id) AS total, SUM(s.passed) AS passed,"
                        + " ROUND(SUM(s.passed) * 100.0 / NULLIF(COUNT(s.id),0), 1) AS rate"
                        + " FROM score s JOIN registration r ON r.id = s.registration_id"
                        + " JOIN exam_plan p ON p.id = r.plan_id"
                        + " WHERE s.deleted = 0 AND s.review_status = 1"
                        + " GROUP BY p.job_type ORDER BY rate DESC");
    }

    private List<Map<String, Object>> practiceTrend() {
        return jdbc.queryForList(
                "SELECT DATE_FORMAT(create_time,'%m-%d') AS day, COUNT(*) AS total, SUM(correct) AS correct"
                        + " FROM practice_record WHERE exam_id IS NULL AND create_time >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)"
                        + " GROUP BY DATE_FORMAT(create_time,'%m-%d') ORDER BY day");
    }

    /** 审核时效：按 create_time → audit_time 的小时差分档 */
    private List<Map<String, Object>> auditSla() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(item("≤2h", countBetween(0, 2)));
        list.add(item("2-8h", countBetween(2, 8)));
        list.add(item("8-24h", countBetween(8, 24)));
        list.add(item(">24h", countOver(24)));
        return list;
    }

    private Long countBetween(int from, int to) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_time IS NOT NULL"
                        + " AND TIMESTAMPDIFF(HOUR, create_time, audit_time) >= ?"
                        + " AND TIMESTAMPDIFF(HOUR, create_time, audit_time) < ?",
                Long.class, from, to);
    }

    private Long countOver(int from) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_time IS NOT NULL"
                        + " AND TIMESTAMPDIFF(HOUR, create_time, audit_time) >= ?", Long.class, from);
    }

    /** 薄弱知识点：全平台错误率最高的 5 个章节 */
    private List<Map<String, Object>> weakPoints() {
        return jdbc.queryForList(
                "SELECT q.chapter, COUNT(*) AS total, SUM(1 - r.correct) AS wrong,"
                        + " ROUND(SUM(1 - r.correct) * 100.0 / COUNT(*), 1) AS errorRate"
                        + " FROM practice_record r JOIN question q ON q.id = r.question_id WHERE r.exam_id IS NULL"
                        + " GROUP BY q.chapter ORDER BY errorRate DESC LIMIT 5");
    }
}
