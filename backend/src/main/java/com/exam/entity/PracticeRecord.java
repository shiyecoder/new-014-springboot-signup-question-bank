package com.exam.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 练习记录
 */
@Data
@TableName("practice_record")
public class PracticeRecord {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 考生 */
    private Long userId;

    /** 题目 */
    private Long questionId;

    /** 所属模考 */
    private Long examId;

    /** 作答 */
    private String userAnswer;

    /** 是否正确 */
    private Integer correct;

    /** 耗时秒 */
    private Integer costSeconds;

    /** 作答时间 */
    private LocalDateTime createTime;
}
