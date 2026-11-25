package com.exam.controller;

import com.exam.common.LoginUser;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.service.MockExamService;
import com.exam.service.PracticeService;
import com.exam.service.RegistrationService;
import com.exam.service.ScoreService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 考生端接口：考试计划、报名、练习、模考、成绩（路径与需求文档 5.3 一致）
 */
@RestController
@RequestMapping("/api")
public class PortalController {

    @Resource
    private RegistrationService registrationService;
    @Resource
    private PracticeService practiceService;
    @Resource
    private MockExamService mockExamService;
    @Resource
    private ScoreService scoreService;

    /* ------------------------------ 考试计划 ------------------------------ */

    @GetMapping("/plan/list")
    public Result<PageResult<Map<String, Object>>> plans(
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "9") int size) {
        return Result.ok(registrationService.planList(jobType, status, keyword, Math.max(page, 1),
                Math.min(Math.max(size, 1), 50)));
    }

    @GetMapping("/plan/{id}")
    public Result<Map<String, Object>> plan(@PathVariable Long id) {
        return Result.ok(registrationService.planDetail(id));
    }

    /* ------------------------------ 报名 ------------------------------ */

    @PostMapping("/registration")
    public Result<Map<String, Object>> submit(@RequestBody Map<String, Object> body) {
        Long planId = Long.valueOf(String.valueOf(body.get("planId")));
        Integer years = body.get("workYears") == null ? null
                : Integer.valueOf(String.valueOf(body.get("workYears")));
        String materials = body.get("materials") == null ? null
                : com.alibaba.fastjson2.JSON.toJSONString(body.get("materials"));
        return Result.ok(registrationService.submit(LoginUser.id(), planId,
                str(body.get("name")), str(body.get("idCardNo")), str(body.get("phone")), years, materials));
    }

    @GetMapping("/registration/my")
    public Result<PageResult<Map<String, Object>>> myRegistrations(
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(registrationService.myList(LoginUser.id(), auditStatus, Math.max(page, 1),
                Math.min(Math.max(size, 1), 50)));
    }

    @GetMapping("/registration/{id}")
    public Result<Map<String, Object>> registrationDetail(@PathVariable Long id) {
        Map<String, Object> data = registrationService.detail(id);
        Object owner = data.get("userId");
        if (owner != null && !String.valueOf(owner).equals(String.valueOf(LoginUser.id()))
                && !"ADMIN".equals(LoginUser.role()) && !"AUDITOR".equals(LoginUser.role())) {
            return Result.fail(403, "无权查看他人的报名记录");
        }
        return Result.ok(data);
    }

    @PutMapping("/registration/{id}/resubmit")
    public Result<Void> resubmit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String materials = com.alibaba.fastjson2.JSON.toJSONString(body.get("materials"));
        registrationService.resubmit(id, LoginUser.id(), materials);
        return Result.ok();
    }

    @PostMapping("/registration/{id}/pay")
    public Result<Map<String, Object>> pay(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, String> body) {
        String method = body == null ? null : body.get("payMethod");
        return Result.ok(registrationService.pay(id, LoginUser.id(), method));
    }

    /* ------------------------------ 题库练习 ------------------------------ */

    @GetMapping("/question/practice")
    public Result<List<Map<String, Object>>> practice(
            @RequestParam String jobType,
            @RequestParam String level,
            @RequestParam(required = false) String chapter,
            @RequestParam(defaultValue = "10") int count) {
        return Result.ok(practiceService.practice(jobType, level, chapter, count));
    }

    @GetMapping("/question/chapters")
    public Result<List<Map<String, Object>>> chapters(@RequestParam String jobType,
                                                      @RequestParam String level) {
        return Result.ok(practiceService.chapters(jobType, level));
    }

    @GetMapping("/practice/progress")
    public Result<List<Map<String, Object>>> progress(@RequestParam String jobType,
                                                      @RequestParam String level) {
        return Result.ok(practiceService.progress(LoginUser.id(), jobType, level));
    }

    @PostMapping("/practice/submit")
    public Result<Map<String, Object>> submitAnswer(@RequestBody Map<String, Object> body) {
        Long qid = Long.valueOf(String.valueOf(body.get("questionId")));
        Integer cost = body.get("costSeconds") == null ? null
                : Integer.valueOf(String.valueOf(body.get("costSeconds")));
        return Result.ok(practiceService.submit(LoginUser.id(), qid, str(body.get("userAnswer")), cost, null));
    }

    @GetMapping("/practice/wrong")
    public Result<PageResult<Map<String, Object>>> wrong(@RequestParam(required = false) String jobType,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return Result.ok(practiceService.wrongBook(LoginUser.id(), jobType, Math.max(page, 1),
                Math.min(Math.max(size, 1), 50)));
    }

    @DeleteMapping("/practice/wrong/{questionId}")
    public Result<Void> removeWrong(@PathVariable Long questionId) {
        practiceService.removeWrong(LoginUser.id(), questionId);
        return Result.ok();
    }

    @GetMapping("/practice/report")
    public Result<Map<String, Object>> report() {
        return Result.ok(practiceService.report(LoginUser.id()));
    }

    /* ------------------------------ 模拟考试 ------------------------------ */

    @PostMapping("/mock-exam/start")
    public Result<Map<String, Object>> startMock(@RequestBody Map<String, String> body) {
        return Result.ok(mockExamService.start(LoginUser.id(), body.get("jobType"), body.get("level")));
    }

    @GetMapping("/mock-exam/{id}")
    public Result<Map<String, Object>> mock(@PathVariable Long id) {
        return Result.ok(mockExamService.get(id, LoginUser.id()));
    }

    @GetMapping("/mock-exam/my")
    public Result<List<Map<String, Object>>> myMocks() {
        return Result.ok(mockExamService.myList(LoginUser.id()));
    }

    @PostMapping("/mock-exam/{id}/submit")
    @SuppressWarnings("unchecked")
    public Result<Map<String, Object>> submitMock(@PathVariable Long id,
                                                  @RequestBody Map<String, Object> body) {
        Map<String, String> answers = new HashMap<>();
        Object raw = body.get("answers");
        if (raw instanceof Map) {
            ((Map<String, Object>) raw).forEach((k, v) -> answers.put(k, v == null ? null : String.valueOf(v)));
        }
        return Result.ok(mockExamService.submit(id, LoginUser.id(), answers));
    }

    @PostMapping("/mock-exam/{id}/appeal")
    public Result<Void> appeal(@PathVariable Long id, @RequestBody Map<String, String> body) {
        mockExamService.appeal(id, LoginUser.id(), body.get("reason"));
        return Result.ok();
    }

    /* ------------------------------ 成绩 ------------------------------ */

    @GetMapping("/score/my")
    public Result<List<Map<String, Object>>> myScores() {
        return Result.ok(scoreService.myScores(LoginUser.id()));
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
