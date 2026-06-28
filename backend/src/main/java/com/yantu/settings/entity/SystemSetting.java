package com.yantu.settings.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("system_setting")
public class SystemSetting {
    private Long id;
    private Long userId;
    private String subjectsJson;
    private String defaultSubject;
    private String musicId;
    private Boolean musicEnabled;
    private Integer defaultPomodoroMinutes;
    private String theme;
    private String aiWrongQuestionSaveMode;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
