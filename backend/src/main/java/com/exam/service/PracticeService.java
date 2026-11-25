package com.exam.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.common.BizException;
import com.exam.common.PageResult;
import com.exam.entity.PracticeRecord;
import com.exam.entity.Question;
import com.exam.mapper.PracticeRecordMapper;
import com.exam.mapper.QuestionMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 题库练习：按章节取题（不下发答案）、即时判分、错题本、学情报告。
 * 错题本口径：同一题目取该考生最近一次作答，correct=0 才进入错题本；答对后自动移出。
 */
@Service
public class PracticeService {

    @Resource
    private QuestionMapper questionMapper;
    @Resource
    private PracticeRecordMapper recordMapper;
    @Resource
    private JdbcTemplate jdbc;

    /** 取练习题：按工种 / 等级 / 章节随机抽题，返回体不含答案与解析 */
    public List<Map<String, Object>> practice(String jobType, String level, String chapter, int count) {
        List<Question> list = questionMapper.selectList(new QueryWrapper<Question>()
                .eq("job_type", jobType)
                .eq("level", level)
                .eq(chapter != null && !chapter.isBlank(), "chapter", chapter)
                .last("ORDER BY RAND() LIMIT " + Math.min(Math.max(count, 1), 50)));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Question q : list) {
            out.add(toClient(q, false));
        }
        return out;
    }

    /**
     * 提交单题作答：判分后写入 practice_record，返回对错与解析
     */
    public Map<String, Object> submit(Long userId, Long questionId, String userAnswer, Integer costSeconds,
                                      Long examId) {
        Question q = questionMapper.selectById(questionId);
        if (q == null) {
            throw new BizException("题目不存在或已下架");
        }
        String mine = normalize(userAnswer);
        String right = normalize(q.getAnswer());
        boolean correct = !mine.isEmpty() && mine.equals(right);

        PracticeRecord r = new PracticeRecord();
        r.setUserId(userId);
        r.setQuestionId(questionId);
        r.setExamId(examId);
        r.setUserAnswer(mine.isEmpty() ? "-" : mine);
        r.setCorrect(correct ? 1 : 0);
        r.setCostSeconds(costSeconds == null ? null : Math.max(costSeconds, 0));
        r.setCreateTime(LocalDateTime.now());
        recordMapper.insert(r);

        Map<String, Object> data = new HashMap<>();
        data.put("correct", correct);
        data.put("answer", q.getAnswer());
        data.put("analysis", q.getAnalysis());
        data.put("recordId", r.getId());
        return data;
    }

    /** 错题本：每道题取最近一次作答，仍为错的才展示 */
    public PageResult<Map<String, Object>> wrongBook(Long userId, String jobType, int page, int size) {
        StringBuilder where = new StringBuilder(
                " WHERE r.user_id = ? AND r.exam_id IS NULL AND r.correct = 0 AND r.id = ("
                        + " SELECT MAX(r2.id) FROM practice_record r2"
                        + " WHERE r2.user_id = r.user_id AND r2.question_id = r.question_id AND r2.exam_id IS NULL) ");
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (jobType != null && !jobType.isBlank()) {
            where.append(" AND q.job_type = ? ");
            args.add(jobType);
        }
        String base = " FROM practice_record r JOIN question q ON q.id = r.question_id" + where;
        Long total = jdbc.queryForObject("SELECT COUNT(*)" + base, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((page - 1) * size);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT q.id, q.job_type AS jobType, q.level, q.chapter, q.q_type AS qType, q.content,"
                        + " q.options, q.answer, q.analysis, r.user_answer AS userAnswer,"
                        + " DATE_FORMAT(r.create_time,'%Y-%m-%d %H:%i:%s') AS wrongTime,"
                        + " (SELECT COUNT(*) FROM practice_record r3 WHERE r3.user_id = r.user_id"
                        + "  AND r3.question_id = r.question_id AND r3.correct = 0) AS wrongTimes"
                        + base + " ORDER BY r.id DESC LIMIT ? OFFSET ?", pageArgs.toArray());
        for (Map<String, Object> m : records) {
            m.put("options", parseOptions((String) m.get("options")));
        }
        return PageResult.of(records, total == null ? 0 : total, page, size);
    }

    /** 移出错题本：再答对一次即可（此处提供手动移除，写一条 correct=1 的虚拟记录） */
    public void removeWrong(Long userId, Long questionId) {
        Question q = questionMapper.selectById(questionId);
        if (q == null) {
            throw new BizException("题目不存在");
        }
        PracticeRecord r = new PracticeRecord();
        r.setUserId(userId);
        r.setQuestionId(questionId);
        r.setUserAnswer(q.getAnswer());
        r.setCorrect(1);
        r.setCostSeconds(0);
        r.setCreateTime(LocalDateTime.now());
        recordMapper.insert(r);
    }

    /**
     * 学情报告：练习量、正确率、章节分布、近 7 日趋势、薄弱知识点
     */
    public Map<String, Object> report(Long userId) {
        Map<String, Object> data = new HashMap<>();
        Map<String, Object> total = jdbc.queryForMap(
                "SELECT COUNT(*) AS total, IFNULL(SUM(correct),0) AS correct,"
                        + " IFNULL(ROUND(AVG(cost_seconds)),0) AS avgSeconds"
                        + " FROM practice_record WHERE user_id = ? AND exam_id IS NULL", userId);
        data.put("total", total.get("total"));
        data.put("correct", total.get("correct"));
        long t = ((Number) total.get("total")).longValue();
        long c = ((Number) total.get("correct")).longValue();
        data.put("accuracy", t == 0 ? 0 : Math.round(c * 1000.0 / t) / 10.0);
        data.put("avgSeconds", total.get("avgSeconds"));

        data.put("byChapter", jdbc.queryForList(
                "SELECT q.chapter, COUNT(*) AS total, SUM(r.correct) AS correct,"
                        + " ROUND(SUM(r.correct) * 100.0 / COUNT(*), 1) AS accuracy"
                        + " FROM practice_record r JOIN question q ON q.id = r.question_id"
                        + " WHERE r.user_id = ? AND r.exam_id IS NULL GROUP BY q.chapter ORDER BY total DESC", userId));

        data.put("trend", jdbc.queryForList(
                "SELECT DATE_FORMAT(create_time,'%m-%d') AS day, COUNT(*) AS total, SUM(correct) AS correct"
                        + " FROM practice_record WHERE user_id = ? AND exam_id IS NULL AND create_time >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)"
                        + " GROUP BY DATE_FORMAT(create_time,'%m-%d') ORDER BY day", userId));

        data.put("weakPoints", jdbc.queryForList(
                "SELECT q.chapter, COUNT(*) AS total, SUM(1 - r.correct) AS wrong,"
                        + " ROUND(SUM(1 - r.correct) * 100.0 / COUNT(*), 1) AS errorRate"
                        + " FROM practice_record r JOIN question q ON q.id = r.question_id"
                        + " WHERE r.user_id = ? AND r.exam_id IS NULL GROUP BY q.chapter HAVING wrong > 0"
                        + " ORDER BY errorRate DESC LIMIT 5", userId));

        data.put("recentMocks", jdbc.queryForList(
                "SELECT id, job_type AS jobType, level, score, status,"
                        + " DATE_FORMAT(submit_time,'%Y-%m-%d %H:%i') AS submitTime"
                        + " FROM mock_exam WHERE user_id = ? AND status <> 0 ORDER BY id DESC LIMIT 5", userId));
        return data;
    }

    /** 章节列表：前端练习页左侧目录 */
    public List<Map<String, Object>> chapters(String jobType, String level) {
        return jdbc.queryForList(
                "SELECT chapter, COUNT(*) AS total FROM question"
                        + " WHERE job_type = ? AND level = ? AND deleted = 0 GROUP BY chapter ORDER BY MIN(id)",
                jobType, level);
    }

    /** 章节掌握度：已答题数 / 总题数 */
    public List<Map<String, Object>> progress(Long userId, String jobType, String level) {
        return jdbc.queryForList(
                "SELECT q.chapter, COUNT(DISTINCT q.id) AS total,"
                        + " COUNT(DISTINCT CASE WHEN r.user_id IS NOT NULL THEN q.id END) AS done,"
                        + " IFNULL(ROUND(SUM(CASE WHEN r.correct = 1 THEN 1 ELSE 0 END) * 100.0"
                        + "   / NULLIF(COUNT(r.id), 0), 1), 0) AS accuracy"
                        + " FROM question q"
                        + " LEFT JOIN practice_record r ON r.question_id = q.id AND r.user_id = ?"
                        + "   AND r.exam_id IS NULL"
                        + " WHERE q.job_type = ? AND q.level = ? AND q.deleted = 0"
                        + " GROUP BY q.chapter ORDER BY MIN(q.id)", userId, jobType, level);
    }

    private Map<String, Object> toClient(Question q, boolean withAnswer) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", q.getId());
        m.put("jobType", q.getJobType());
        m.put("level", q.getLevel());
        m.put("chapter", q.getChapter());
        m.put("qType", q.getQType());
        m.put("content", q.getContent());
        m.put("options", parseOptions(q.getOptions()));
        if (withAnswer) {
            m.put("answer", q.getAnswer());
            m.put("analysis", q.getAnalysis());
        }
        return m;
    }

    @SuppressWarnings("rawtypes")
    private List<Map> parseOptions(String json) {
        try {
            return json == null ? new ArrayList<>() : JSON.parseArray(json, Map.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** 多选题答案统一排序后再比较，避免 "AB" 与 "BA" 判错 */
    private String normalize(String answer) {
        if (answer == null) {
            return "";
        }
        char[] cs = answer.replace(",", "").replace(" ", "").toUpperCase().toCharArray();
        Arrays.sort(cs);
        return new String(cs);
    }
}
