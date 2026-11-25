package com.exam.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.exam.common.BizException;
import com.exam.common.LoginUser;
import com.exam.common.PageResult;
import com.exam.entity.AdmissionTicket;
import com.exam.entity.ExamPlan;
import com.exam.entity.Registration;
import com.exam.mapper.AdmissionTicketMapper;
import com.exam.mapper.ExamPlanMapper;
import com.exam.mapper.RegistrationMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 报名主流程：提交 → 审核（通过 / 退回补正）→ 缴费 → 生成准考证。
 * 状态机（registration）：
 *   audit_status 0 待审 → 1 通过 / 2 退回；退回可重新提交回到 0
 *   pay_status 0 未付 → 1 已付，只有 audit_status=1 才允许缴费（需求文档 3.4 关键规则 1）
 */
@Service
public class RegistrationService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Resource
    private JdbcTemplate jdbc;
    @Resource
    private ExamPlanMapper planMapper;
    @Resource
    private RegistrationMapper regMapper;
    @Resource
    private AdmissionTicketMapper ticketMapper;

    /* ------------------------------ 考试计划 ------------------------------ */

    /** 计划列表：带已报名人数，支持工种 / 状态 / 关键词筛选 */
    public PageResult<Map<String, Object>> planList(String jobType, Integer status, String keyword,
                                                   int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE p.deleted = 0 ");
        List<Object> args = new ArrayList<>();
        if (jobType != null && !jobType.isBlank()) {
            where.append(" AND p.job_type = ? ");
            args.add(jobType);
        }
        if (status != null) {
            where.append(" AND p.status = ? ");
            args.add(status);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (p.title LIKE ? OR p.job_type LIKE ?) ");
            args.add("%" + keyword.trim() + "%");
            args.add("%" + keyword.trim() + "%");
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM exam_plan p" + where, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((page - 1) * size);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT p.id, p.plan_no AS planNo, p.title, p.job_type AS jobType, p.level,"
                        + " DATE_FORMAT(p.exam_date,'%Y-%m-%d') AS examDate, p.exam_time AS examTime,"
                        + " p.exam_room AS examRoom, p.fee, p.material_required AS materialRequired,"
                        + " p.quota, p.cover, p.status,"
                        + " (SELECT COUNT(*) FROM registration r WHERE r.plan_id = p.id AND r.deleted = 0) AS enrolled"
                        + " FROM exam_plan p" + where + " ORDER BY p.status ASC, p.exam_date ASC LIMIT ? OFFSET ?",
                pageArgs.toArray());
        return PageResult.of(records, total == null ? 0 : total, page, size);
    }

    public Map<String, Object> planDetail(Long id) {
        Map<String, Object> plan = jdbc.queryForMap(
                "SELECT p.id, p.plan_no AS planNo, p.title, p.job_type AS jobType, p.level,"
                        + " DATE_FORMAT(p.exam_date,'%Y-%m-%d') AS examDate, p.exam_time AS examTime,"
                        + " p.exam_room AS examRoom, p.fee, p.material_required AS materialRequired,"
                        + " p.quota, p.cover, p.status, p.remark,"
                        + " (SELECT COUNT(*) FROM registration r WHERE r.plan_id = p.id AND r.deleted = 0) AS enrolled"
                        + " FROM exam_plan p WHERE p.id = ? AND p.deleted = 0", id);
        String material = (String) plan.get("materialRequired");
        plan.put("materials", material == null || material.isBlank()
                ? new ArrayList<>() : Arrays.asList(material.split(",")));
        // 正在进行的练习/题库维度也一并给出，前端省一次请求
        plan.put("questionCount", jdbc.queryForObject(
                "SELECT COUNT(*) FROM question WHERE job_type = ? AND level = ? AND deleted = 0",
                Long.class, plan.get("jobType"), plan.get("level")));
        return plan;
    }

    /* ------------------------------ 报名 ------------------------------ */

    /**
     * 提交报名：同一考生同一计划只能有一条有效报名
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(Long userId, Long planId, String name, String idCardNo,
                                      String phone, Integer workYears, String materialsJson) {
        ExamPlan plan = planMapper.selectById(planId);
        if (plan == null || plan.getDeleted() == 1) {
            throw new BizException("考试计划不存在");
        }
        if (plan.getStatus() == null || plan.getStatus() != 1) {
            throw new BizException("该批次当前不可报名（未开始或已截止）");
        }
        Long dup = regMapper.selectCount(new QueryWrapper<Registration>()
                .eq("user_id", userId).eq("plan_id", planId));
        if (dup > 0) {
            throw new BizException("你已提交过该批次的报名，请到「我的报名」查看进度");
        }
        if (name == null || name.isBlank() || idCardNo == null || idCardNo.isBlank()
                || phone == null || phone.isBlank()) {
            throw new BizException("姓名、身份证号、手机号均为必填");
        }
        List<Map> mats = parseMaterials(materialsJson);
        int required = plan.getMaterialRequired() == null ? 0
                : plan.getMaterialRequired().split(",").length;
        if (mats.size() < required) {
            throw new BizException("材料未上传齐全，本批次需 " + required + " 项，当前 " + mats.size() + " 项");
        }

        Registration reg = new Registration();
        reg.setPlanId(planId);
        reg.setUserId(userId);
        reg.setName(name.trim());
        reg.setIdCardNo(mask(idCardNo.trim()));
        reg.setPhone(phone.trim());
        reg.setWorkYears(workYears);
        reg.setMaterials(JSON.toJSONString(mats));
        reg.setAuditStatus(0);
        reg.setPayStatus(0);
        reg.setCreateTime(LocalDateTime.now());
        regMapper.insert(reg);

        reg.setRegNo(buildRegNo(reg.getId()));
        regMapper.updateById(reg);

        Map<String, Object> data = new HashMap<>();
        data.put("id", reg.getId());
        data.put("regNo", reg.getRegNo());
        data.put("auditStatus", 0);
        return data;
    }

    /** 退回补正：仅 audit_status=2 可重提，重提后回到待审 */
    @Transactional(rollbackFor = Exception.class)
    public void resubmit(Long id, Long userId, String materialsJson) {
        Registration reg = regMapper.selectById(id);
        if (reg == null || !reg.getUserId().equals(userId)) {
            throw new BizException("报名记录不存在");
        }
        if (reg.getAuditStatus() != 2) {
            throw new BizException("只有被退回的报名才能补正材料");
        }
        List<Map> mats = parseMaterials(materialsJson);
        ExamPlan plan = planMapper.selectById(reg.getPlanId());
        int required = plan == null || plan.getMaterialRequired() == null ? 0
                : plan.getMaterialRequired().split(",").length;
        if (mats.size() < required) {
            throw new BizException("材料仍未齐全，需 " + required + " 项，当前 " + mats.size() + " 项");
        }
        reg.setMaterials(JSON.toJSONString(mats));
        reg.setAuditStatus(0);
        reg.setAuditOpinion(null);
        reg.setAuditorId(null);
        reg.setAuditTime(null);
        regMapper.updateById(reg);
    }

    /**
     * 缴费：材料未通过审核不可缴费；缴费成功即生成准考证
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> pay(Long id, Long userId, String payMethod) {
        Registration reg = regMapper.selectById(id);
        if (reg == null || !reg.getUserId().equals(userId)) {
            throw new BizException("报名记录不存在");
        }
        if (reg.getAuditStatus() == null || reg.getAuditStatus() != 1) {
            throw new BizException("材料未通过审核，暂不可缴费");
        }
        if (reg.getPayStatus() != null && reg.getPayStatus() == 1) {
            throw new BizException("该报名已缴费，请勿重复支付");
        }
        ExamPlan plan = planMapper.selectById(reg.getPlanId());
        reg.setPayStatus(1);
        reg.setPayAmount(plan == null ? BigDecimal.ZERO : plan.getFee());
        reg.setPayMethod(payMethod == null || payMethod.isBlank() ? "微信" : payMethod);
        reg.setPayTime(LocalDateTime.now());
        regMapper.updateById(reg);

        AdmissionTicket ticket = ticketMapper.selectOne(new QueryWrapper<AdmissionTicket>()
                .eq("registration_id", reg.getId()));
        if (ticket == null && plan != null) {
            ticket = new AdmissionTicket();
            ticket.setTicketNo("ZKP" + LocalDate.now().format(DAY) + String.format("%04d", reg.getId()));
            ticket.setRegistrationId(reg.getId());
            ticket.setExamDate(plan.getExamDate());
            ticket.setExamRoom(plan.getExamRoom());
            ticket.setSeatNo(String.format("%02d", (int) (reg.getId() * 7 % 60) + 1));
            ticket.setCreateTime(LocalDateTime.now());
            ticketMapper.insert(ticket);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("payAmount", reg.getPayAmount());
        data.put("payTime", reg.getPayTime());
        data.put("ticketNo", ticket == null ? null : ticket.getTicketNo());
        data.put("seatNo", ticket == null ? null : ticket.getSeatNo());
        return data;
    }

    /** 我的报名列表 */
    public PageResult<Map<String, Object>> myList(Long userId, Integer auditStatus, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE r.deleted = 0 AND r.user_id = ? ");
        List<Object> args = new ArrayList<>();
        args.add(userId);
        if (auditStatus != null) {
            where.append(" AND r.audit_status = ? ");
            args.add(auditStatus);
        }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM registration r" + where, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((page - 1) * size);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT r.id, r.reg_no AS regNo, r.name, r.audit_status AS auditStatus,"
                        + " r.audit_opinion AS auditOpinion, r.pay_status AS payStatus, r.pay_amount AS payAmount,"
                        + " DATE_FORMAT(r.create_time,'%Y-%m-%d %H:%i:%s') AS createTime,"
                        + " p.title AS planTitle, p.job_type AS jobType, p.level, p.fee, p.cover,"
                        + " DATE_FORMAT(p.exam_date,'%Y-%m-%d') AS examDate, p.exam_room AS examRoom"
                        + " FROM registration r LEFT JOIN exam_plan p ON p.id = r.plan_id"
                        + where + " ORDER BY r.id DESC LIMIT ? OFFSET ?", pageArgs.toArray());
        for (Map<String, Object> m : records) {
            m.put("ticketNo", jdbc.query("SELECT ticket_no FROM admission_ticket WHERE registration_id = ?",
                    rs -> rs.next() ? rs.getString(1) : null, m.get("id")));
        }
        return PageResult.of(records, total == null ? 0 : total, page, size);
    }

    /** 报名详情：计划信息 + 材料 + 准考证 */
    public Map<String, Object> detail(Long id) {
        Map<String, Object> data = jdbc.queryForMap(
                "SELECT r.id, r.reg_no AS regNo, r.plan_id AS planId, r.user_id AS userId, r.name,"
                        + " r.id_card_no AS idCardNo, r.phone, r.work_years AS workYears, r.materials,"
                        + " r.audit_status AS auditStatus, r.audit_opinion AS auditOpinion,"
                        + " DATE_FORMAT(r.audit_time,'%Y-%m-%d %H:%i:%s') AS auditTime,"
                        + " r.pay_status AS payStatus, r.pay_amount AS payAmount, r.pay_method AS payMethod,"
                        + " DATE_FORMAT(r.pay_time,'%Y-%m-%d %H:%i:%s') AS payTime,"
                        + " DATE_FORMAT(r.create_time,'%Y-%m-%d %H:%i:%s') AS createTime,"
                        + " p.title AS planTitle, p.job_type AS jobType, p.level, p.fee, p.exam_room AS examRoom,"
                        + " p.material_required AS materialRequired, DATE_FORMAT(p.exam_date,'%Y-%m-%d') AS examDate,"
                        + " p.exam_time AS examTime, p.plan_no AS planNo,"
                        + " u.real_name AS auditorName"
                        + " FROM registration r"
                        + " LEFT JOIN exam_plan p ON p.id = r.plan_id"
                        + " LEFT JOIN sys_user u ON u.id = r.auditor_id"
                        + " WHERE r.id = ? AND r.deleted = 0", id);
        data.put("materials", parseMaterials((String) data.get("materials")));
        List<Map<String, Object>> tickets = jdbc.queryForList(
                "SELECT ticket_no AS ticketNo, DATE_FORMAT(exam_date,'%Y-%m-%d') AS examDate,"
                        + " exam_room AS examRoom, seat_no AS seatNo FROM admission_ticket WHERE registration_id = ?", id);
        data.put("ticket", tickets.isEmpty() ? null : tickets.get(0));
        String required = (String) data.get("materialRequired");
        data.put("requiredMaterials", required == null || required.isBlank()
                ? new ArrayList<>() : Arrays.asList(required.split(",")));
        return data;
    }

    /* ------------------------------ 审核 ------------------------------ */

    /** 审核队列：默认只看待审，可按状态 / 关键词过滤 */
    public PageResult<Map<String, Object>> auditList(Integer auditStatus, String keyword, String jobType,
                                                     Integer payStatus, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE r.deleted = 0 ");
        List<Object> args = new ArrayList<>();
        if (auditStatus != null) {
            // -1 表示「已审记录」：通过 + 退回，不等于 0
            if (auditStatus == -1) {
                where.append(" AND r.audit_status <> 0 ");
            } else {
                where.append(" AND r.audit_status = ? ");
                args.add(auditStatus);
            }
        }
        if (jobType != null && !jobType.isBlank()) {
            where.append(" AND p.job_type = ? ");
            args.add(jobType);
        }
        if (payStatus != null) {
            where.append(" AND r.pay_status = ? ");
            args.add(payStatus);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (r.name LIKE ? OR r.reg_no LIKE ? OR r.phone LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            args.add(kw);
            args.add(kw);
            args.add(kw);
        }
        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration r LEFT JOIN exam_plan p ON p.id = r.plan_id" + where,
                Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(size);
        pageArgs.add((page - 1) * size);
        List<Map<String, Object>> records = jdbc.queryForList(
                "SELECT r.id, r.reg_no AS regNo, r.name, r.phone, r.audit_status AS auditStatus,"
                        + " r.audit_opinion AS auditOpinion, r.pay_status AS payStatus,"
                        + " DATE_FORMAT(r.create_time,'%Y-%m-%d %H:%i:%s') AS createTime,"
                        + " DATE_FORMAT(r.audit_time,'%Y-%m-%d %H:%i:%s') AS auditTime,"
                        + " p.title AS planTitle, p.job_type AS jobType, p.level, p.material_required AS materialRequired,"
                        + " u.real_name AS auditorName,"
                        + " JSON_LENGTH(r.materials) AS materialCount"
                        + " FROM registration r LEFT JOIN exam_plan p ON p.id = r.plan_id"
                        + " LEFT JOIN sys_user u ON u.id = r.auditor_id" + where
                        + " ORDER BY r.audit_status ASC, r.id DESC LIMIT ? OFFSET ?", pageArgs.toArray());
        return PageResult.of(records, total == null ? 0 : total, page, size);
    }

    /**
     * 单条审核：通过置 1，退回置 2（必须填意见）
     */
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, boolean pass, String opinion, Long auditorId) {
        Registration reg = regMapper.selectById(id);
        if (reg == null) {
            throw new BizException("报名记录不存在");
        }
        if (reg.getAuditStatus() != null && reg.getAuditStatus() == 1) {
            throw new BizException("该报名已通过审核，无需重复操作");
        }
        if (!pass && (opinion == null || opinion.isBlank())) {
            throw new BizException("退回时必须填写退回原因");
        }
        reg.setAuditStatus(pass ? 1 : 2);
        reg.setAuditOpinion(pass ? (opinion == null || opinion.isBlank() ? "材料齐全，予以通过" : opinion) : opinion);
        reg.setAuditorId(auditorId);
        reg.setAuditTime(LocalDateTime.now());
        regMapper.updateById(reg);
    }

    /** 批量审核：仅处理待审记录，返回实际处理条数 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchAudit(List<Long> ids, boolean pass, String opinion, Long auditorId) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请先勾选需要审核的报名");
        }
        int ok = 0;
        int skipped = 0;
        for (Long id : ids) {
            Registration reg = regMapper.selectById(id);
            if (reg == null || reg.getAuditStatus() != 0) {
                skipped++;
                continue;
            }
            reg.setAuditStatus(pass ? 1 : 2);
            reg.setAuditOpinion(pass ? "批量审核通过" : (opinion == null ? "批量退回" : opinion));
            reg.setAuditorId(auditorId);
            reg.setAuditTime(LocalDateTime.now());
            regMapper.updateById(reg);
            ok++;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("success", ok);
        data.put("skipped", skipped);
        return data;
    }

    /** 审核台 KPI */
    public Map<String, Object> auditStats() {
        Map<String, Object> m = new HashMap<>();
        m.put("pending", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_status = 0", Long.class));
        m.put("todayAudited", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND DATE(audit_time) = CURDATE()", Long.class));
        m.put("todayPassed", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_status = 1 AND DATE(audit_time) = CURDATE()", Long.class));
        m.put("todayRejected", jdbc.queryForObject(
                "SELECT COUNT(*) FROM registration WHERE deleted = 0 AND audit_status = 2 AND DATE(audit_time) = CURDATE()", Long.class));
        m.put("avgHours", jdbc.queryForObject(
                "SELECT IFNULL(ROUND(AVG(TIMESTAMPDIFF(MINUTE, create_time, audit_time)) / 60, 1), 0)"
                        + " FROM registration WHERE deleted = 0 AND audit_time IS NOT NULL", Double.class));
        m.put("pendingReview", jdbc.queryForObject(
                "SELECT COUNT(*) FROM score WHERE deleted = 0 AND review_status = 0", Long.class));
        return m;
    }

    /* ------------------------------ 工具 ------------------------------ */

    private String buildRegNo(Long id) {
        return "ZK" + LocalDate.now().format(DAY) + String.format("%06d", id);
    }

    /** 身份证脱敏：保留前 4 位与后 4 位 */
    private String mask(String idCard) {
        if (idCard.length() <= 8) {
            return idCard;
        }
        return idCard.substring(0, 4) + "*".repeat(idCard.length() - 8) + idCard.substring(idCard.length() - 4);
    }

    @SuppressWarnings("rawtypes")
    private List<Map> parseMaterials(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return JSON.parseArray(json, Map.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** 审核员仅能处理自己机构的数据，这里用当前登录人做兜底校验 */
    public Long currentAuditor() {
        return LoginUser.id();
    }
}
