package com.yantu.service;

import com.yantu.entity.StudyRecord;

public interface StudyTimerService {
    StudyRecord startPomodoro(Long userId, Long planId, String subject, int plannedMinutes);

    StudyRecord getRunningRecord(Long userId);

    StudyRecord completePomodoro(Long userId);

    void cancelPomodoro(Long userId);
}
