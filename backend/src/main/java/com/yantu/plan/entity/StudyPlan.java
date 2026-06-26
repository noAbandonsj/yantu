package com.yantu.plan.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("study_plan")
public class StudyPlan {
    private Long id;
    private Long userId;
    private String title;
    private String subject;
    private Integer dailyTargetMinutes;
    private LocalDate startDate;
    private LocalDate targetDate;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
