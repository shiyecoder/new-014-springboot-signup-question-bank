package com.exam.controller;

import com.exam.common.LoginUser;
import com.exam.common.OpLog;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.service.MockExamService;
import com.exam.service.RegistrationService;
import com.exam.service.ScoreService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 审核员工作台：材料审核（单条 / 批量）、成绩导入与复核、模考申诉复核、通过率查看
 */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    @Resource
    private RegistrationService registrationService;
    @Resource
    private ScoreService scoreService;
    @Resource
    private MockExamService mockExamService;

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(registrationService.auditStats());
    }

    @GetMapping("/registration/list")
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) Integer payStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(registrationService.auditList(auditStatus, keyword, jobType, payStatus, Math.max(page, 1),
                Math.min(Math.max(size, 1), 100)));
    }

    @GetMapping("/registration/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(registrationService.detail(id));
    }

    @PutMapping("/registration/{id}/audit")
    @OpLog(module = "报名审核", action = "单条审核报名")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean pass = Boolean.parseBoolean(String.valueOf(body.getOrDefault("pass", false)));
        registrationService.audit(id, pass, str(body.get("opinion")), LoginUser.id());
        return Result.ok();
    }

    @PutMapping("/registration/batch")
    @OpLog(module = "报名审核", action = "批量审核报名")
    @SuppressWarnings("unchecked")
    public Result<Map<String, Object>> batch(@RequestBody Map<String, Object> body) {
        List<Long> ids = new java.util.ArrayList<>();
        Object raw = body.get("ids");
        if (raw instanceof List) {
            for (Object o : (List<Object>) raw) {
                ids.add(Long.valueOf(String.valueOf(o)));
            }
        }
        boolean pass = Boolean.parseBoolean(String.valueOf(body.getOrDefault("pass", true)));
        return Result.ok(registrationService.batchAudit(ids, pass, str(body.get("opinion")), LoginUser.id()));
    }

    /* ------------------------------ 成绩 ------------------------------ */

    @PostMapping("/score/import")
    @OpLog(module = "成绩管理", action = "批量导入成绩")
    public Result<Map<String, Object>> importScore(@RequestParam("file") MultipartFile file) {
        return Result.ok(scoreService.importScores(file));
    }

    @GetMapping("/score/list")
    public Result<PageResult<Map<String, Object>>> scoreList(
            @RequestParam(required = false) Integer reviewStatus,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(scoreService.list(reviewStatus, jobType, keyword, Math.max(page, 1),
                Math.min(Math.max(size, 1), 100)));
    }

    @PutMapping("/score/{id}/review")
    @OpLog(module = "成绩管理", action = "复核成绩")
    public Result<Void> review(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean pass = Boolean.parseBoolean(String.valueOf(body.getOrDefault("pass", true)));
        scoreService.review(id, pass, LoginUser.id());
        return Result.ok();
    }

    /* ------------------------------ 模考申诉 ------------------------------ */

    @GetMapping("/appeal/list")
    public Result<List<Map<String, Object>>> appeals() {
        return Result.ok(mockExamService.appealList());
    }

    @PutMapping("/appeal/{id}")
    @OpLog(module = "模拟考试", action = "模考申诉重判")
    public Result<Void> appealReview(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean accept = Boolean.parseBoolean(String.valueOf(body.getOrDefault("accept", false)));
        Integer add = body.get("addScore") == null ? null : Integer.valueOf(String.valueOf(body.get("addScore")));
        mockExamService.appealReview(id, accept, add, str(body.get("result")));
        return Result.ok();
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
