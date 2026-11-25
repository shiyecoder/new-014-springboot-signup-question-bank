package com.exam.controller;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.exam.common.BizException;
import com.exam.common.LoginUser;
import com.exam.common.OpLog;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.entity.ExamPlan;
import com.exam.entity.Question;
import com.exam.entity.SysMenu;
import com.exam.entity.SysNotice;
import com.exam.entity.SysRole;
import com.exam.entity.SysUser;
import com.exam.mapper.ExamPlanMapper;
import com.exam.mapper.QuestionMapper;
import com.exam.mapper.SysMenuMapper;
import com.exam.mapper.SysNoticeMapper;
import com.exam.mapper.SysRoleMapper;
import com.exam.mapper.SysUserMapper;
import com.exam.service.MenuService;
import com.exam.service.RegistrationService;
import com.exam.service.ScoreService;
import com.exam.service.StatService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 机构管理端：看板、考试计划、报名、题库、成绩、用户、角色菜单、菜单、公告、日志
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    @Resource
    private JdbcTemplate jdbc;
    @Resource
    private ExamPlanMapper planMapper;
    @Resource
    private QuestionMapper questionMapper;
    @Resource
    private SysUserMapper userMapper;
    @Resource
    private SysRoleMapper roleMapper;
    @Resource
    private SysMenuMapper menuMapper;
    @Resource
    private SysNoticeMapper noticeMapper;
    @Resource
    private StatService statService;
    @Resource
    private RegistrationService registrationService;
    @Resource
    private ScoreService scoreService;
    @Resource
    private MenuService menuService;

    /* ------------------------------ 看板 ------------------------------ */

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(statService.dashboard());
    }

    /* ------------------------------ 考试计划 ------------------------------ */

    @GetMapping("/plan/list")
    public Result<PageResult<Map<String, Object>>> plans(
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(registrationService.planList(jobType, status, keyword, Math.max(page, 1),
                Math.min(Math.max(size, 1), 100)));
    }

    @PostMapping("/plan")
    @OpLog(module = "考试计划", action = "新增考试计划")
    public Result<Void> createPlan(@RequestBody ExamPlan plan) {
        validatePlan(plan);
        plan.setId(null);
        plan.setCreateTime(LocalDateTime.now());
        plan.setDeleted(0);
        if (plan.getPlanNo() == null || plan.getPlanNo().isBlank()) {
            plan.setPlanNo("PL" + System.currentTimeMillis() / 1000);
        }
        planMapper.insert(plan);
        return Result.ok();
    }

    @PutMapping("/plan/{id}")
    @OpLog(module = "考试计划", action = "修改考试计划")
    public Result<Void> updatePlan(@PathVariable Long id, @RequestBody ExamPlan plan) {
        validatePlan(plan);
        plan.setId(id);
        planMapper.updateById(plan);
        return Result.ok();
    }

    @DeleteMapping("/plan/{id}")
    @OpLog(module = "考试计划", action = "下架考试计划")
    public Result<Void> deletePlan(@PathVariable Long id) {
        Long regs = jdbc.queryForObject("SELECT COUNT(*) FROM registration WHERE plan_id = ? AND deleted = 0",
                Long.class, id);
        if (regs != null && regs > 0) {
            throw new BizException("该计划已有 " + regs + " 条报名，不能删除，可将状态改为已截止");
        }
        planMapper.deleteById(id);
        return Result.ok();
    }

    private void validatePlan(ExamPlan plan) {
        if (plan.getTitle() == null || plan.getTitle().isBlank()) {
            throw new BizException("考试名称不能为空");
        }
        if (plan.getJobType() == null || plan.getLevel() == null || plan.getExamDate() == null) {
            throw new BizException("工种、等级、考试日期均为必填");
        }
        if (plan.getFee() == null) {
            throw new BizException("请填写报考费用");
        }
    }

    /* ------------------------------ 报名 ------------------------------ */

    @GetMapping("/registration/list")
    public Result<PageResult<Map<String, Object>>> registrations(
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) Integer payStatus,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(registrationService.auditList(auditStatus, keyword, jobType, payStatus, Math.max(page, 1),
                Math.min(Math.max(size, 1), 100)));
    }

    /* ------------------------------ 题库 ------------------------------ */

    @GetMapping("/question/list")
    public Result<PageResult<Map<String, Object>>> questions(
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) Integer qType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        StringBuilder where = new StringBuilder(" WHERE deleted = 0 ");
        List<Object> args = new ArrayList<>();
        if (jobType != null && !jobType.isBlank()) {
            where.append(" AND job_type = ? ");
            args.add(jobType);
        }
        if (level != null && !level.isBlank()) {
            where.append(" AND level = ? ");
            args.add(level);
        }
        if (qType != null) {
            where.append(" AND q_type = ? ");
            args.add(qType);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (content LIKE ? OR chapter LIKE ?) ");
            args.add("%" + keyword.trim() + "%");
            args.add("%" + keyword.trim() + "%");
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM question" + where, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(Math.min(Math.max(size, 1), 100));
        pageArgs.add((Math.max(page, 1) - 1) * Math.min(Math.max(size, 1), 100));
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT id, job_type AS jobType, level, chapter, q_type AS qType, content, options, answer,"
                        + " analysis, difficulty, DATE_FORMAT(update_time,'%Y-%m-%d %H:%i') AS updateTime"
                        + " FROM question" + where + " ORDER BY id DESC LIMIT ? OFFSET ?", pageArgs.toArray());
        for (Map<String, Object> m : records) {
            Object opt = m.get("options");
            if (opt != null) {
                try {
                    m.put("options", JSON.parseArray(String.valueOf(opt)));
                } catch (Exception ignored) {
                    m.put("options", new ArrayList<>());
                }
            }
        }
        return Result.ok(PageResult.of(records, total == null ? 0 : total, Math.max(page, 1),
                Math.min(Math.max(size, 1), 100)));
    }

    @PostMapping("/question")
    @OpLog(module = "题库管理", action = "新增题目")
    public Result<Void> createQuestion(@RequestBody Map<String, Object> body) {
        Question q = mapQuestion(body);
        q.setCreateTime(LocalDateTime.now());
        q.setDeleted(0);
        questionMapper.insert(q);
        return Result.ok();
    }

    @PutMapping("/question/{id}")
    @OpLog(module = "题库管理", action = "修改题目")
    public Result<Void> updateQuestion(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Question q = mapQuestion(body);
        q.setId(id);
        questionMapper.updateById(q);
        return Result.ok();
    }

    @DeleteMapping("/question/{id}")
    @OpLog(module = "题库管理", action = "删除题目")
    public Result<Void> deleteQuestion(@PathVariable Long id) {
        questionMapper.deleteById(id);
        return Result.ok();
    }

    @SuppressWarnings("unchecked")
    private Question mapQuestion(Map<String, Object> body) {
        Question q = new Question();
        q.setJobType(str(body.get("jobType")));
        q.setLevel(str(body.get("level")));
        q.setChapter(str(body.get("chapter")));
        q.setQType(body.get("qType") == null ? 1 : Integer.valueOf(String.valueOf(body.get("qType"))));
        q.setContent(str(body.get("content")));
        Object options = body.get("options");
        q.setOptions(options == null ? "[]" : JSON.toJSONString(options));
        q.setAnswer(str(body.get("answer")));
        q.setAnalysis(str(body.get("analysis")));
        q.setDifficulty(body.get("difficulty") == null ? 2 : Integer.valueOf(String.valueOf(body.get("difficulty"))));
        if (q.getContent() == null || q.getAnswer() == null) {
            throw new BizException("题干与正确答案不能为空");
        }
        return q;
    }

    /* ------------------------------ 成绩 ------------------------------ */

    @GetMapping("/score/list")
    public Result<PageResult<Map<String, Object>>> scores(
            @RequestParam(required = false) Integer reviewStatus,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(scoreService.list(reviewStatus, jobType, keyword, Math.max(page, 1),
                Math.min(Math.max(size, 1), 100)));
    }

    @GetMapping("/stat/pass-rate")
    public Result<Map<String, Object>> passRate(@RequestParam(required = false) String jobType,
                                                @RequestParam(required = false) String level) {
        return Result.ok(scoreService.passRate(jobType, level));
    }

    /* ------------------------------ 用户 ------------------------------ */

    @GetMapping("/user/list")
    public Result<PageResult<Map<String, Object>>> users(
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        StringBuilder where = new StringBuilder(" WHERE deleted = 0 ");
        List<Object> args = new ArrayList<>();
        if (roleCode != null && !roleCode.isBlank()) {
            where.append(" AND role_code = ? ");
            args.add(roleCode);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (username LIKE ? OR real_name LIKE ? OR phone LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            args.add(kw);
            args.add(kw);
            args.add(kw);
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user" + where, Long.class, args.toArray());
        int s = Math.min(Math.max(size, 1), 100);
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(s);
        pageArgs.add((Math.max(page, 1) - 1) * s);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT id, username, real_name AS realName, phone, avatar, role_code AS roleCode, status,"
                        + " DATE_FORMAT(last_login_at,'%Y-%m-%d %H:%i') AS lastLoginAt,"
                        + " DATE_FORMAT(create_time,'%Y-%m-%d') AS createTime"
                        + " FROM sys_user" + where + " ORDER BY id LIMIT ? OFFSET ?", pageArgs.toArray());
        for (Map<String, Object> m : records) {
            m.put("roleName", roleName(String.valueOf(m.get("roleCode"))));
        }
        return Result.ok(PageResult.of(records, total == null ? 0 : total, Math.max(page, 1), s));
    }

    @PostMapping("/user")
    @OpLog(module = "用户管理", action = "新增员工账号")
    public Result<Void> createUser(@RequestBody Map<String, Object> body) {
        String username = str(body.get("username"));
        if (username == null || username.isBlank()) {
            throw new BizException("登录账号不能为空");
        }
        Long dup = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", username));
        if (dup > 0) {
            throw new BizException("该账号已存在");
        }
        SysUser u = new SysUser();
        u.setUsername(username);
        String pwd = str(body.get("password"));
        u.setPassword(ENCODER.encode(pwd == null || pwd.isBlank() ? "123456" : pwd));
        u.setRealName(str(body.get("realName")));
        u.setPhone(str(body.get("phone")));
        u.setAvatar(str(body.get("avatar")) == null ? "/uploads/seed/avatar/04.jpg" : str(body.get("avatar")));
        u.setRoleCode(str(body.get("roleCode")) == null ? "CANDIDATE" : str(body.get("roleCode")));
        u.setStatus(1);
        userMapper.insert(u);
        return Result.ok();
    }

    @PutMapping("/user/{id}")
    @OpLog(module = "用户管理", action = "修改员工账号")
    public Result<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException("账号不存在");
        }
        if (body.get("realName") != null) {
            u.setRealName(str(body.get("realName")));
        }
        if (body.get("phone") != null) {
            u.setPhone(str(body.get("phone")));
        }
        if (body.get("roleCode") != null) {
            u.setRoleCode(str(body.get("roleCode")));
        }
        if (body.get("status") != null) {
            u.setStatus(Integer.valueOf(String.valueOf(body.get("status"))));
        }
        userMapper.updateById(u);
        return Result.ok();
    }

    @PutMapping("/user/{id}/status")
    @OpLog(module = "用户管理", action = "启用/禁用账号")
    public Result<Void> toggleUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        if (id.equals(LoginUser.id())) {
            throw new BizException("不能禁用当前登录账号");
        }
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException("账号不存在");
        }
        u.setStatus(Integer.valueOf(String.valueOf(body.getOrDefault("status", 1))));
        userMapper.updateById(u);
        return Result.ok();
    }

    @DeleteMapping("/user/{id}")
    @OpLog(module = "用户管理", action = "删除员工账号")
    public Result<Void> deleteUser(@PathVariable Long id) {
        if (id.equals(LoginUser.id())) {
            throw new BizException("不能删除当前登录账号");
        }
        userMapper.deleteById(id);
        return Result.ok();
    }

    /* ------------------------------ 角色与菜单 ------------------------------ */

    @GetMapping("/role/list")
    public Result<List<Map<String, Object>>> roles() {
        List<SysRole> list = roleMapper.selectList(new QueryWrapper<SysRole>().orderByAsc("id"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysRole r : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("code", r.getCode());
            m.put("name", r.getName());
            m.put("permissions", r.getPermissions());
            m.put("remark", r.getRemark());
            m.put("userCount", jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE role_code = ? AND deleted = 0", Long.class, r.getCode()));
            m.put("menuCount", menuService.roleMenuIds(r.getId()).size());
            out.add(m);
        }
        return Result.ok(out);
    }

    @GetMapping("/role/{id}/menus")
    public Result<List<Long>> roleMenus(@PathVariable Long id) {
        return Result.ok(menuService.roleMenuIds(id));
    }

    @PutMapping("/role/{id}/menus")
    @OpLog(module = "角色管理", action = "为角色分配菜单")
    @SuppressWarnings("unchecked")
    public Result<Void> saveRoleMenus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        List<Long> ids = new ArrayList<>();
        Object raw = body.get("menuIds");
        if (raw instanceof List) {
            for (Object o : (List<Object>) raw) {
                ids.add(Long.valueOf(String.valueOf(o)));
            }
        }
        menuService.saveRoleMenus(id, ids);
        return Result.ok();
    }

    @GetMapping("/menu/list")
    public Result<List<Map<String, Object>>> menuTree() {
        return Result.ok(menuService.allTree());
    }

    @GetMapping("/menu/assign-tree")
    public Result<List<Map<String, Object>>> assignTree() {
        return Result.ok(menuService.assignTree());
    }

    @PostMapping("/menu")
    @OpLog(module = "系统管理", action = "新增菜单")
    public Result<Void> createMenu(@RequestBody SysMenu menu) {
        menuService.save(menu, true);
        return Result.ok();
    }

    @PutMapping("/menu/{id}")
    @OpLog(module = "系统管理", action = "修改菜单")
    public Result<Void> updateMenu(@PathVariable Long id, @RequestBody SysMenu menu) {
        menu.setId(id);
        menuService.save(menu, false);
        return Result.ok();
    }

    @DeleteMapping("/menu/{id}")
    @OpLog(module = "系统管理", action = "删除菜单")
    public Result<Void> deleteMenu(@PathVariable Long id) {
        menuService.delete(id);
        return Result.ok();
    }

    /* ------------------------------ 公告 ------------------------------ */

    @GetMapping("/notice/list")
    public Result<PageResult<Map<String, Object>>> notices(
            @RequestParam(required = false) Integer publishStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        List<Object> args = new ArrayList<>();
        if (publishStatus != null) {
            where.append(" AND publish_status = ? ");
            args.add(publishStatus);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND title LIKE ? ");
            args.add("%" + keyword.trim() + "%");
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM sys_notice" + where, Long.class, args.toArray());
        int s = Math.min(Math.max(size, 1), 100);
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(s);
        pageArgs.add((Math.max(page, 1) - 1) * s);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT id, title, content, cover, target_role AS targetRole, publish_status AS publishStatus,"
                        + " DATE_FORMAT(publish_at,'%Y-%m-%d %H:%i') AS publishAt,"
                        + " DATE_FORMAT(create_time,'%Y-%m-%d %H:%i') AS createTime"
                        + " FROM sys_notice" + where + " ORDER BY id DESC LIMIT ? OFFSET ?", pageArgs.toArray());
        return Result.ok(PageResult.of(records, total == null ? 0 : total, Math.max(page, 1), s));
    }

    @PostMapping("/notice")
    @OpLog(module = "公告管理", action = "发布公告")
    public Result<Void> createNotice(@RequestBody SysNotice notice) {
        if (notice.getTitle() == null || notice.getTitle().isBlank()) {
            throw new BizException("公告标题不能为空");
        }
        notice.setId(null);
        notice.setCreateBy(LoginUser.id());
        notice.setCreateTime(LocalDateTime.now());
        if (notice.getPublishStatus() == null) {
            notice.setPublishStatus(1);
        }
        if (notice.getPublishAt() == null && notice.getPublishStatus() == 1) {
            notice.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.insert(notice);
        return Result.ok();
    }

    @PutMapping("/notice/{id}")
    @OpLog(module = "公告管理", action = "修改公告")
    public Result<Void> updateNotice(@PathVariable Long id, @RequestBody SysNotice notice) {
        notice.setId(id);
        if (notice.getPublishStatus() != null && notice.getPublishStatus() == 1
                && notice.getPublishAt() == null) {
            notice.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.updateById(notice);
        return Result.ok();
    }

    @DeleteMapping("/notice/{id}")
    @OpLog(module = "公告管理", action = "删除公告")
    public Result<Void> deleteNotice(@PathVariable Long id) {
        noticeMapper.deleteById(id);
        return Result.ok();
    }

    /* ------------------------------ 日志 ------------------------------ */

    @GetMapping("/log/list")
    public Result<PageResult<Map<String, Object>>> logs(
            @RequestParam(required = false) String module,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1 ");
        List<Object> args = new ArrayList<>();
        if (module != null && !module.isBlank()) {
            where.append(" AND l.module = ? ");
            args.add(module);
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM sys_operation_log l" + where,
                Long.class, args.toArray());
        int s = Math.min(Math.max(size, 1), 100);
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(s);
        pageArgs.add((Math.max(page, 1) - 1) * s);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT l.id, l.module, l.action, l.request_uri AS requestUri, l.request_method AS requestMethod,"
                        + " l.ip, l.cost_ms AS costMs, u.real_name AS operatorName,"
                        + " DATE_FORMAT(l.create_time,'%Y-%m-%d %H:%i:%s') AS createTime"
                        + " FROM sys_operation_log l LEFT JOIN sys_user u ON u.id = l.operator_id" + where
                        + " ORDER BY l.id DESC LIMIT ? OFFSET ?", pageArgs.toArray());
        return Result.ok(PageResult.of(records, total == null ? 0 : total, Math.max(page, 1), s));
    }

    private String roleName(String code) {
        SysRole r = roleMapper.selectOne(new QueryWrapper<SysRole>().eq("code", code));
        return r == null ? code : r.getName();
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
