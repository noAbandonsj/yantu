package com.yantu.settings.vo;

import java.util.List;

public record SystemSettingResponse(
        List<String> subjects,
        String defaultSubject,
        String musicId,
        Boolean musicEnabled,
        Integer defaultPomodoroMinutes,
        String theme,
        String aiWrongQuestionSaveMode
) {
}
