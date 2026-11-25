package com.exam.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.exam.common.BizException;
import com.exam.entity.MockExam;
import com.exam.entity.PracticeRecord;
import com.exam.entity.Question;
import com.exam.mapper.MockExamMapper;
import com.exam.mapper.PracticeRecordMapper;
import com.exam.mapper.QuestionMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 模拟考试：按工种等级随机组卷（20 题 / 100 分 / 120 分钟），交卷即判分；
 * 交卷后 10 分钟内可申诉一次，申诉置为「申诉中」等机构重判（需求文档 3.4 规则 2）。
 */
@Service
public class MockExamService {

    private static final int QUESTION_COUNT = 20;
    private static final int DURATION_MINUTES = 120;
    /** 申诉窗口（分钟） */
    private static final int APPEAL_WINDOW = 10;

    @Resource
    private MockExamMapper examMapper;
    @Resource
    private QuestionMapper questionMapper;
    @Resource
    private PracticeRecordMapper recordMapper;
    @Resource
    private JdbcTemplate jdbc;

    /** 开始模考：随机抽题组卷，返回题目但不下发答案 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> start(Long userId, String jobType, String level) {
        List<Long> ids = jdbc.queryForList(
                "SELECT id FROM question WHERE job_type = ? AND level = ? AND deleted = 0"
                        + " ORDER BY RAND() LIMIT " + QUESTION_COUNT, Long.class, jobType, level);
        if (ids.size() < 5) {
            throw new BizException("该工种题库题目不足，暂时无法组卷");
        }
        MockExam exam = new MockExam();
        exam.setUserId(userId);
        exam.setJobType(jobType);
        exam.setLevel(level);
        exam.setQuestionIds(ids.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse(""));
        exam.setTotalScore(100);
        exam.setStatus(0);
        exam.setStartTime(LocalDateTime.now());
        exam.setCreateTime(LocalDateTime.now());
        examMapper.insert(exam);

        Map<String, Object> data = new HashMap<>();
        data.put("examId", exam.getId());
        data.put("jobType", jobType);
        data.put("level", level);
        data.put("durationMinutes", DURATION_MINUTES);
        data.put("deadline", exam.getStartTime().plusMinutes(DURATION_MINUTES));
        data.put("total", ids.size());
        data.put("questions", loadQuestions(ids, false));
        return data;
    }

    /** 取考试（含题目）；已交卷则带答案、解析与该场作答 */
    public Map<String, Object> get(Long examId, Long userId) {
        MockExam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BizException("模拟考试不存在");
        }
        if (userId != null && !exam.getUserId().equals(userId)) {
            throw new BizException(403, "无权查看他人的模拟考试");
        }
        List<Long> ids = Arrays.stream(exam.getQuestionIds().split(","))
                .filter(s -> !s.isBlank()).map(Long::parseLong).toList();
        boolean submitted = exam.getStatus() != null && exam.getStatus() != 0;
        Map<String, Object> data = new HashMap<>();
        data.put("exam", exam);
        data.put("questions", loadQuestions(ids, submitted));
        if (submitted) {
            Map<Long, String> mine = new HashMap<>();
            for (PracticeRecord r : recordMapper.selectList(new QueryWrapper<PracticeRecord>()
                    .eq("exam_id", examId).eq("user_id", exam.getUserId()))) {
                mine.put(r.getQuestionId(), r.getUserAnswer());
            }
            data.put("myAnswers", mine);
            data.put("appealLeftSeconds", appealLeftSeconds(exam));
        }
        return data;
    }

    /**
     * 交卷：单选题 1 分、多选题 2 分、判断题 1 分，按权重折算成百分制
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(Long examId, Long userId, Map<String, String> answers) {
        MockExam exam = examMapper.selectById(examId);
        if (exam == null || !exam.getUserId().equals(userId)) {
            throw new BizException("模拟考试不存在");
        }
        if (exam.getStatus() != null && exam.getStatus() != 0) {
            throw new BizException("该场考试已交卷，不能重复提交");
        }
        List<Long> ids = Arrays.stream(exam.getQuestionIds().split(","))
                .filter(s -> !s.isBlank()).map(Long::parseLong).toList();
        List<Question> questions = questionMapper.selectBatchIds(ids);
        Map<Long, Question> qmap = new LinkedHashMap<>();
        questions.forEach(q -> qmap.put(q.getId(), q));

        int totalWeight = 0;
        int gotWeight = 0;
        int correctCount = 0;
        List<Map<String, Object>> detail = new ArrayList<>();
        for (Long qid : ids) {
            Question q = qmap.get(qid);
            if (q == null) {
                continue;
            }
            int weight = q.getQType() != null && q.getQType() == 2 ? 2 : 1;
            totalWeight += weight;
            String mine = answers == null ? null : answers.get(String.valueOf(qid));
            String normalMine = normalize(mine);
            boolean ok = !normalMine.isEmpty() && normalMine.equals(normalize(q.getAnswer()));
            if (ok) {
                gotWeight += weight;
                correctCount++;
            }
            PracticeRecord r = new PracticeRecord();
            r.setUserId(userId);
            r.setQuestionId(qid);
            r.setExamId(examId);
            r.setUserAnswer(normalMine.isEmpty() ? "-" : normalMine);
            r.setCorrect(ok ? 1 : 0);
            r.setCreateTime(LocalDateTime.now());
            recordMapper.insert(r);

            Map<String, Object> d = new HashMap<>();
            d.put("questionId", qid);
            d.put("content", q.getContent());
            d.put("myAnswer", normalMine);
            d.put("answer", q.getAnswer());
            d.put("analysis", q.getAnalysis());
            d.put("correct", ok);
            detail.add(d);
        }
        int score = totalWeight == 0 ? 0 : (int) Math.round(gotWeight * 100.0 / totalWeight);

        exam.setScore(score);
        exam.setCorrectCount(correctCount);
        exam.setWrongCount(ids.size() - correctCount);
        exam.setStatus(1);
        exam.setSubmitTime(LocalDateTime.now());
        examMapper.updateById(exam);

        Map<String, Object> data = new HashMap<>();
        data.put("examId", examId);
        data.put("score", score);
        data.put("passed", score >= 60);
        data.put("correctCount", correctCount);
        data.put("wrongCount", ids.size() - correctCount);
        data.put("total", ids.size());
        data.put("submitTime", exam.getSubmitTime());
        data.put("appealLeftSeconds", APPEAL_WINDOW * 60);
        data.put("detail", detail);
        return data;
    }

    /**
     * 申诉重判：仅交卷后 10 分钟内、且未申诉过可提交
     */
    @Transactional(rollbackFor = Exception.class)
    public void appeal(Long examId, Long userId, String reason) {
        MockExam exam = examMapper.selectById(examId);
        if (exam == null || !exam.getUserId().equals(userId)) {
            throw new BizException("模拟考试不存在");
        }
        if (exam.getStatus() == null || exam.getStatus() != 1) {
            throw new BizException("只有已交卷且未申诉的考试可以申诉");
        }
        if (reason == null || reason.isBlank()) {
            throw new BizException("请填写申诉理由");
        }
        if (appealLeftSeconds(exam) <= 0) {
            throw new BizException("已超过 10 分钟申诉时限，不再受理");
        }
        exam.setStatus(2);
        exam.setAppealReason(reason.trim());
        exam.setAppealTime(LocalDateTime.now());
        examMapper.updateById(exam);
    }

    /** 我的模考记录 */
    public List<Map<String, Object>> myList(Long userId) {
        return jdbc.queryForList(
                "SELECT id, job_type AS jobType, level, score, total_score AS totalScore,"
                        + " correct_count AS correctCount, wrong_count AS wrongCount, status,"
                        + " DATE_FORMAT(start_time,'%Y-%m-%d %H:%i') AS startTime,"
                        + " DATE_FORMAT(submit_time,'%Y-%m-%d %H:%i') AS submitTime,"
                        + " appeal_reason AS appealReason, appeal_result AS appealResult"
                        + " FROM mock_exam WHERE user_id = ? ORDER BY id DESC LIMIT 20", userId);
    }

    /** 申诉列表：机构端查看待重判记录 */
    public List<Map<String, Object>> appealList() {
        return jdbc.queryForList(
                "SELECT m.id, u.real_name AS userName, m.job_type AS jobType, m.level, m.score,"
                        + " m.appeal_reason AS appealReason, DATE_FORMAT(m.appeal_time,'%Y-%m-%d %H:%i') AS appealTime"
                        + " FROM mock_exam m LEFT JOIN sys_user u ON u.id = m.user_id"
                        + " WHERE m.status = 2 ORDER BY m.id DESC LIMIT 50");
    }

    /** 复核结论：重判通过则加分并置为已重判 */
    @Transactional(rollbackFor = Exception.class)
    public void appealReview(Long examId, boolean accept, Integer addScore, String result) {
        MockExam exam = examMapper.selectById(examId);
        if (exam == null || exam.getStatus() != 2) {
            throw new BizException("该场考试不在申诉中");
        }
        if (accept && addScore != null && addScore != 0) {
            exam.setScore(Math.min(100, (exam.getScore() == null ? 0 : exam.getScore()) + addScore));
        }
        exam.setStatus(3);
        exam.setAppealResult(result == null || result.isBlank()
                ? (accept ? "申诉成立，已按重判结果调整分数" : "经复核维持原判") : result);
        examMapper.updateById(exam);
    }

    /** 剩余申诉秒数，负数表示已超时 */
    private long appealLeftSeconds(MockExam exam) {
        if (exam.getSubmitTime() == null) {
            return 0;
        }
        long used = Duration.between(exam.getSubmitTime(), LocalDateTime.now()).getSeconds();
        return APPEAL_WINDOW * 60L - used;
    }

    /** 组卷题目：未交卷时剔除答案与解析，防止前端直接看到正确答案 */
    private List<Map<String, Object>> loadQuestions(List<Long> ids, boolean withAnswer) {
        List<Question> list = questionMapper.selectBatchIds(ids);
        Map<Long, Question> map = new LinkedHashMap<>();
        list.forEach(q -> map.put(q.getId(), q));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Long id : ids) {
            Question q = map.get(id);
            if (q == null) {
                continue;
            }
            Map<String, Object> m = new HashMap<>();
            m.put("id", q.getId());
            m.put("chapter", q.getChapter());
            m.put("qType", q.getQType());
            m.put("content", q.getContent());
            m.put("options", JSON.parseArray(q.getOptions()));
            if (withAnswer) {
                m.put("answer", q.getAnswer());
                m.put("analysis", q.getAnalysis());
            }
            out.add(m);
        }
        return out;
    }

    private String normalize(String answer) {
        if (answer == null) {
            return "";
        }
        char[] cs = answer.replace(",", "").replace(" ", "").toUpperCase().toCharArray();
        Arrays.sort(cs);
        return new String(cs);
    }
}
