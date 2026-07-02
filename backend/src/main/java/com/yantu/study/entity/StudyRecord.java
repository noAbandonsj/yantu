package com.yantu.study.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("study_record")
public class StudyRecord {
    private Long id;
    private Long userId;
    private Long planId;
    private String subject;
    private String recordType;
    private String status;
    private Integer plannedMinutes;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationMinutes;
    private LocalDateTime pausedAt;
    private Integer pausedSeconds;
    private LocalDate studyDate;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
