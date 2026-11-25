package com.exam.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 题库
 */
@Data
@TableName("question")
public class Question {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 工种 */
    private String jobType;

    /** 等级 */
    private String level;

    /** 章节 */
    private String chapter;

    /** 1 单选 2 多选 3 判断 */
    private Integer qType;

    /** 题干 */
    private String content;

    /** 选项 JSON */
    private String options;

    /** 正确答案 */
    private String answer;

    /** 解析 */
    private String analysis;

    /** 1 易 2 中 3 难 */
    private Integer difficulty;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 */
    private Integer deleted;
}
