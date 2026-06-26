package com.yantu.study.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("checkin")
public class Checkin {
    private Long id;
    private Long userId;
    private LocalDate checkinDate;
    private Integer studyMinutes;
    private String remark;
    private LocalDateTime createdAt;
}
