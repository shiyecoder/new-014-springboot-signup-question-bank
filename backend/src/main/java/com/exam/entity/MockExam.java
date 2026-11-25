package com.exam.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 模拟考试
 */
@Data
@TableName("mock_exam")
public class MockExam {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 考生 */
    private Long userId;

    /** 工种 */
    private String jobType;

    /** 等级 */
    private String level;

    /** 题目 ID 列表 */
    private String questionIds;

    /** 总分 */
    private Integer totalScore;

    /** 得分 */
    private Integer score;

    /** 答对题数 */
    private Integer correctCount;

    /** 答错题数 */
    private Integer wrongCount;

    /** 0 进行中 1 已交卷 2 申诉中 3 已重判 */
    private Integer status;

    /** 开考时间 */
    private LocalDateTime startTime;

    /** 交卷时间 */
    private LocalDateTime submitTime;

    /** 申诉理由 */
    private String appealReason;

    /** 申诉时间 */
    private LocalDateTime appealTime;

    /** 重判结论 */
    private String appealResult;

    /** 创建时间 */
    private LocalDateTime createTime;
}
