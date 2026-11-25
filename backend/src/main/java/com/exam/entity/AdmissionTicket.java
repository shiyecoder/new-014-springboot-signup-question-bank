package com.exam.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 准考证
 */
@Data
@TableName("admission_ticket")
public class AdmissionTicket {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 准考证号 */
    private String ticketNo;

    /** 报名记录 */
    private Long registrationId;

    /** 考试日期 */
    private LocalDate examDate;

    /** 考场 */
    private String examRoom;

    /** 座位号 */
    private String seatNo;

    /** 生成时间 */
    private LocalDateTime createTime;
}
