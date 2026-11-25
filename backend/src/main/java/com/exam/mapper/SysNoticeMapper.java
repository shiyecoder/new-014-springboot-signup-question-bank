package com.exam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.exam.entity.SysNotice;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公告表数据访问：单表 CRUD 由 MyBatis-Plus 提供，复杂统计在 Service 里用 JdbcTemplate
 */
@Mapper
public interface SysNoticeMapper extends BaseMapper<SysNotice> {
}
