package com.exam.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 考试计划
 */
@Data
@TableName("exam_plan")
public class ExamPlan {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 计划编号 */
    private String planNo;

    /** 考试名称 */
    private String title;

    /** 工种 */
    private String jobType;

    /** 等级 */
    private String level;

    /** 考试日期 */
    private LocalDate examDate;

    /** 考试时段 */
    private String examTime;

    /** 考点 */
    private String examRoom;

    /** 费用 */
    private BigDecimal fee;

    /** 材料清单 */
    private String materialRequired;

    /** 计划人数 */
    private Integer quota;

    /** 封面图 */
    private String cover;

    /** 0 未开始 1 报名中 2 已截止 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 */
    private Integer deleted;
}
