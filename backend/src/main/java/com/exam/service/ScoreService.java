package com.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.exam.common.BizException;
import com.exam.common.PageResult;
import com.exam.entity.Registration;
import com.exam.entity.Score;
import com.exam.mapper.RegistrationMapper;
import com.exam.mapper.ScoreMapper;
import com.exam.util.SimpleXlsxReader;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 成绩模块：Excel/CSV 批量导入 → 待复核 → 复核通过才对外发布（需求文档 3.4 规则 3）。
 * 导入文件列顺序：报名号 | 理论分 | 实操分（首行可为表头，自动识别）。
 */
@Slf4j
@Service
public class ScoreService {

    private static final DateTimeFormatter BATCH_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    /** 及格线：理论与实操均需 ≥60 */
    private static final BigDecimal PASS_LINE = new BigDecimal("60");

    @Resource
    private ScoreMapper scoreMapper;
    @Resource
    private RegistrationMapper regMapper;
    @Resource
    private JdbcTemplate jdbc;

    /**
     * 批量导入：xlsx 用内置解析器，csv/txt 按行切分；已存在的成绩覆盖为待复核
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importScores(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择成绩文件（.xlsx / .csv）");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        List<List<String>> rows;
        try {
            if (name.endsWith(".xlsx")) {
                rows = SimpleXlsxReader.read(file.getBytes());
            } else {
                rows = readCsv(file);
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("文件读取失败：" + e.getMessage());
        }
        if (rows.isEmpty()) {
            throw new BizException("文件内容为空");
        }
        String batch = "B" + LocalDateTime.now().format(BATCH_FMT);
        int ok = 0;
        int fail = 0;
        List<String> errors = new ArrayList<>();
        int start = isHeader(rows.get(0)) ? 1 : 0;
        for (int i = start; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.isEmpty() || row.get(0).isBlank()) {
                continue;
            }
            String regNo = row.get(0).trim();
            try {
                BigDecimal theory = parseScore(row, 1);
                BigDecimal practice = parseScore(row, 2);
                Registration reg = regMapper.selectOne(new QueryWrapper<Registration>()
                        .eq("reg_no", regNo).last("limit 1"));
                if (reg == null) {
                    throw new BizException("报名号不存在");
                }
                boolean passed = theory.compareTo(PASS_LINE) >= 0 && practice.compareTo(PASS_LINE) >= 0;
                Score exists = scoreMapper.selectOne(new QueryWrapper<Score>()
                        .eq("registration_id", reg.getId()).last("limit 1"));
                Score s = exists == null ? new Score() : exists;
                s.setRegistrationId(reg.getId());
                s.setTheoryScore(theory);
                s.setPracticeScore(practice);
                s.setPassed(passed ? 1 : 0);
                s.setImportBatch(batch);
                s.setReviewStatus(0);
                s.setCertNo(null);
                if (exists == null) {
                    s.setCreateTime(LocalDateTime.now());
                    scoreMapper.insert(s);
                } else {
                    scoreMapper.updateById(s);
                }
                ok++;
            } catch (Exception e) {
                fail++;
                if (errors.size() < 8) {
                    errors.add("第 " + (i + 1) + " 行 " + regNo + "：" + e.getMessage());
                }
            }
        }
        Map<String, Object> data = new HashMap<>();
        data.put("batch", batch);
        data.put("success", ok);
        data.put("fail", fail);
        data.put("errors", errors);
        return data;
    }

    /** 成绩列表（审核员复核 / 机构查询共用） */
    public PageResult<Map<String, Object>> list(Integer reviewStatus, String jobType, String keyword,
                                                int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE s.deleted = 0 ");
        List<Object> args = new ArrayList<>();
        if (reviewStatus != null) {
            where.append(" AND s.review_status = ? ");
            args.add(reviewStatus);
        }
        if (jobType != null && !jobType.isBlank()) {
            where.append(" AND p.job_type = ? ");
            args.add(jobType);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (r.name LIKE ? OR r.reg_no LIKE ?) ");
            args.add("%" + keyword.trim() + "%");
            args.add("%" + keyword.trim() + "%");
        }
        String base = " FROM score s"
                + " LEFT JOIN registration r ON r.id = s.registration_id"
                + " LEFT JOIN exam_plan p ON p.id = r.plan_id"
                + " LEFT JOIN sys_user u ON u.id = s.reviewer_id" + where;
        Long total = jdbc.queryForObject("SELECT COUNT(*)" + base, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((page - 1) * size);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT s.id, s.theory_score AS theoryScore, s.practice_score AS practiceScore, s.passed,"
                        + " s.cert_no AS certNo, s.import_batch AS importBatch, s.review_status AS reviewStatus,"
                        + " DATE_FORMAT(s.review_time,'%Y-%m-%d %H:%i') AS reviewTime,"
                        + " DATE_FORMAT(s.create_time,'%Y-%m-%d %H:%i') AS createTime,"
                        + " r.reg_no AS regNo, r.name, p.title AS planTitle, p.job_type AS jobType, p.level,"
                        + " u.real_name AS reviewerName" + base
                        + " ORDER BY s.review_status ASC, s.id DESC LIMIT ? OFFSET ?", pageArgs.toArray());
        return PageResult.of(records, total == null ? 0 : total, page, size);
    }

    /**
     * 复核：通过则发布并生成证书编号，退回则置为已退回（可重新导入）
     */
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, boolean pass, Long reviewerId) {
        Score s = scoreMapper.selectById(id);
        if (s == null) {
            throw new BizException("成绩记录不存在");
        }
        if (s.getReviewStatus() != null && s.getReviewStatus() == 1) {
            throw new BizException("该成绩已发布，不能重复复核");
        }
        s.setReviewerId(reviewerId);
        s.setReviewTime(LocalDateTime.now());
        if (pass) {
            s.setReviewStatus(1);
            s.setPublishTime(LocalDateTime.now());
            if (s.getPassed() != null && s.getPassed() == 1 && (s.getCertNo() == null || s.getCertNo().isBlank())) {
                s.setCertNo("ZY" + LocalDateTime.now().format(BATCH_FMT) + String.format("%03d", s.getId() % 1000));
            }
        } else {
            s.setReviewStatus(2);
        }
        scoreMapper.updateById(s);
    }

    /** 考生查自己的成绩：只返回已发布的 */
    public List<Map<String, Object>> myScores(Long userId) {
        return jdbc.queryForList(
                "SELECT s.id, s.theory_score AS theoryScore, s.practice_score AS practiceScore, s.passed,"
                        + " s.cert_no AS certNo, DATE_FORMAT(s.publish_time,'%Y-%m-%d') AS publishTime,"
                        + " r.reg_no AS regNo, p.title AS planTitle, p.job_type AS jobType, p.level,"
                        + " DATE_FORMAT(p.exam_date,'%Y-%m-%d') AS examDate"
                        + " FROM score s"
                        + " JOIN registration r ON r.id = s.registration_id"
                        + " LEFT JOIN exam_plan p ON p.id = r.plan_id"
                        + " WHERE r.user_id = ? AND s.review_status = 1 AND s.deleted = 0"
                        + " ORDER BY p.exam_date DESC", userId);
    }

    /** 通过率统计：按计划（批次）/ 工种 / 等级三个维度 */
    public Map<String, Object> passRate(String jobType, String level) {
        StringBuilder where = new StringBuilder(" WHERE s.deleted = 0 AND s.review_status = 1 ");
        List<Object> args = new ArrayList<>();
        if (jobType != null && !jobType.isBlank()) {
            where.append(" AND p.job_type = ? ");
            args.add(jobType);
        }
        if (level != null && !level.isBlank()) {
            where.append(" AND p.level = ? ");
            args.add(level);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("byPlan", jdbc.queryForList(
                "SELECT p.plan_no AS planNo, p.title AS planTitle, p.job_type AS jobType, p.level,"
                        + " COUNT(*) AS total, SUM(s.passed) AS passed,"
                        + " ROUND(SUM(s.passed) * 100.0 / COUNT(*), 1) AS rate,"
                        + " ROUND(AVG(s.theory_score), 1) AS avgTheory, ROUND(AVG(s.practice_score), 1) AS avgPractice"
                        + " FROM score s JOIN registration r ON r.id = s.registration_id"
                        + " LEFT JOIN exam_plan p ON p.id = r.plan_id" + where
                        + " GROUP BY p.id ORDER BY p.exam_date DESC", args.toArray()));
        data.put("byJob", jdbc.queryForList(
                "SELECT p.job_type AS jobType, COUNT(*) AS total, SUM(s.passed) AS passed,"
                        + " ROUND(SUM(s.passed) * 100.0 / COUNT(*), 1) AS rate"
                        + " FROM score s JOIN registration r ON r.id = s.registration_id"
                        + " LEFT JOIN exam_plan p ON p.id = r.plan_id" + where
                        + " GROUP BY p.job_type ORDER BY rate DESC", args.toArray()));
        data.put("byLevel", jdbc.queryForList(
                "SELECT p.level, COUNT(*) AS total, SUM(s.passed) AS passed,"
                        + " ROUND(SUM(s.passed) * 100.0 / COUNT(*), 1) AS rate"
                        + " FROM score s JOIN registration r ON r.id = s.registration_id"
                        + " LEFT JOIN exam_plan p ON p.id = r.plan_id" + where
                        + " GROUP BY p.level ORDER BY p.level", args.toArray()));
        return data;
    }

    private boolean isHeader(List<String> row) {
        String first = row.isEmpty() ? "" : row.get(0);
        return first.contains("报名号") || first.contains("准考证") || "regNo".equalsIgnoreCase(first);
    }

    @SuppressWarnings("java:S2629")
    private BigDecimal parseScore(List<String> row, int idx) {
        if (row.size() <= idx || row.get(idx).isBlank()) {
            throw new BizException("缺少分数列");
        }
        try {
            BigDecimal v = new BigDecimal(row.get(idx).trim());
            if (v.compareTo(BigDecimal.ZERO) < 0 || v.compareTo(new BigDecimal("100")) > 0) {
                throw new BizException("分数应在 0–100 之间");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new BizException("分数格式错误：" + row.get(idx));
        }
    }

    private List<List<String>> readCsv(MultipartFile file) throws Exception {
        List<List<String>> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                rows.add(List.of(line.split("[,，\\t]")));
            }
        }
        return rows;
    }
}
