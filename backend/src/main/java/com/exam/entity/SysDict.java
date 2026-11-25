package com.exam.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 字典表
 */
@Data
@TableName("sys_dict")
public class SysDict {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 字典类型 */
    private String dictType;

    /** 字典键 */
    private String dictKey;

    /** 字典值 */
    private String dictValue;

    /** 排序 */
    private Integer sort;
}
