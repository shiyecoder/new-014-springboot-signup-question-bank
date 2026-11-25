package com.exam.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.exam.common.LoginUser;
import com.exam.common.PageResult;
import com.exam.common.Result;
import com.exam.entity.SysDict;
import com.exam.entity.SysNotice;
import com.exam.mapper.SysDictMapper;
import com.exam.mapper.SysNoticeMapper;
import com.exam.service.MenuService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 公共接口：公告、字典、动态菜单（登录后按角色下发）
 */
@RestController
@RequestMapping("/api")
public class CommonController {

    @Resource
    private SysNoticeMapper noticeMapper;
    @Resource
    private SysDictMapper dictMapper;
    @Resource
    private MenuService menuService;
    @Resource
    private JdbcTemplate jdbc;

    /**
     * 公告列表：只下发已发布的；target_role 为空表示面向全体（考生端会据此过滤）
     */
    @GetMapping("/notice/list")
    public Result<PageResult<Map<String, Object>>> notices(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String targetRole) {
        String role = targetRole != null ? targetRole : LoginUser.role();
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);
        String where = " WHERE publish_status = 1 AND (target_role IS NULL OR target_role = '' ";
        List<Object> args = new ArrayList<>();
        if (role != null) {
            where += " OR target_role = ? ";
            args.add(role);
        }
        where += ") ";
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM sys_notice" + where, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(s);
        pageArgs.add((p - 1) * s);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT id, title, content, cover, target_role AS targetRole,"
                        + " DATE_FORMAT(IFNULL(publish_at, create_time),'%Y-%m-%d %H:%i') AS publishAt"
                        + " FROM sys_notice" + where + " ORDER BY IFNULL(publish_at, create_time) DESC LIMIT ? OFFSET ?",
                pageArgs.toArray());
        return Result.ok(PageResult.of(records, total == null ? 0 : total, p, s));
    }

    @GetMapping("/notice/{id}")
    public Result<SysNotice> notice(@PathVariable Long id) {
        return Result.ok(noticeMapper.selectById(id));
    }

    /** 字典：工种、等级、题型、各类状态 */
    @GetMapping("/dict/{type}")
    public Result<List<Map<String, Object>>> dict(@PathVariable String type) {
        List<SysDict> list = dictMapper.selectList(new QueryWrapper<SysDict>()
                .eq("dict_type", type).orderByAsc("sort"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysDict d : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("key", d.getDictKey());
            m.put("value", d.getDictValue());
            out.add(m);
        }
        return Result.ok(out);
    }

    /** 当前登录人的动态菜单 */
    @GetMapping("/menu/routes")
    public Result<List<Map<String, Object>>> routes() {
        return Result.ok(menuService.menusOfRole(LoginUser.role()));
    }
}
