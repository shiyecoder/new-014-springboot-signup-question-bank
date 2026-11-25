package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.AdmissionTicket;
import org.apache.ibatis.annotations.Mapper;

/**
 * 准考证数据访问：单表 CRUD 由 MyBatis-Plus 提供，复杂统计在 Service 里用 JdbcTemplate
 */
@Mapper
public interface AdmissionTicketMapper extends BaseMapper<AdmissionTicket> {
}
