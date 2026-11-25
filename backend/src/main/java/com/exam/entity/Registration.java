package com.exam.entity;

import java.time.LocalDateTime;
import java.math.BigDecimal;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 报名记录
 */
@Data
@TableName("registration")
public class Registration {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 报名号 */
    private String regNo;

    /** 考试计划 */
    private Long planId;

    /** 考生 */
    private Long userId;

    /** 姓名 */
    private String name;

    /** 身份证号 */
    private String idCardNo;

    /** 手机号 */
    private String phone;

    /** 从业年限 */
    private Integer workYears;

    /** 材料文件 JSON */
    private String materials;

    /** 0 待审 1 通过 2 退回 */
    private Integer auditStatus;

    /** 审核意见 */
    private String auditOpinion;

    /** 审核员 */
    private Long auditorId;

    /** 审核时间 */
    private LocalDateTime auditTime;

    /** 0 未付 1 已付 */
    private Integer payStatus;

    /** 实付金额 */
    private BigDecimal payAmount;

    /** 支付方式 */
    private String payMethod;

    /** 缴费时间 */
    private LocalDateTime payTime;

    /** 提交时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 */
    private Integer deleted;
}
