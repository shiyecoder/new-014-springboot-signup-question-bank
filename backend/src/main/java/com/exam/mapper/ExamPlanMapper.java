package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.ExamPlan;
import org.apache.ibatis.annotations.Mapper;

/**
 * 考试计划数据访问：单表 CRUD 由 MyBatis-Plus 提供，复杂统计在 Service 里用 JdbcTemplate
 */
@Mapper
public interface ExamPlanMapper extends BaseMapper<ExamPlan> {
}
