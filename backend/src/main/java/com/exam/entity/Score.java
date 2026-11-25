package com.exam.entity;

import java.time.LocalDateTime;
import java.math.BigDecimal;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 成绩
 */
@Data
@TableName("score")
public class Score {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 报名 */
    private Long registrationId;

    /** 理论分 */
    private BigDecimal theoryScore;

    /** 实操分 */
    private BigDecimal practiceScore;

    /** 是否通过 */
    private Integer passed;

    /** 证书编号 */
    private String certNo;

    /** 导入批次 */
    private String importBatch;

    /** 0 待复核 1 已发布 2 已退回 */
    private Integer reviewStatus;

    /** 复核人 */
    private Long reviewerId;

    /** 复核时间 */
    private LocalDateTime reviewTime;

    /** 发布时间 */
    private LocalDateTime publishTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 */
    private Integer deleted;
}
