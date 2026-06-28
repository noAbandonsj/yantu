package com.yantu.settings.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.entity.SystemSetting;
import com.yantu.settings.mapper.SystemSettingMapper;
import com.yantu.settings.vo.SystemSettingResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SystemSettingService {
    private static final List<String> DEFAULT_SUBJECTS = List.of("数学", "英语", "政治", "专业课");
    private static final Set<String> MUSIC_IDS = Set.of("none", "piano_spirited_away");
    private static final Set<String> THEMES = Set.of("ink", "night", "grid", "sakura");
    private static final Set<String> AI_WRONG_MODES = Set.of("DRAFT_CONFIRM", "AUTO_SAVE");

    private final SystemSettingMapper settingMapper;
    private final ObjectMapper objectMapper;

    public SystemSettingService(SystemSettingMapper settingMapper, ObjectMapper objectMapper) {
        this.settingMapper = settingMapper;
        this.objectMapper = objectMapper;
    }

    public SystemSettingResponse get(Long userId) {
        SystemSetting setting = findByUserId(userId);
        if (setting == null) {
            return defaults();
        }
        return toResponse(setting);
    }

    @Transactional
    public SystemSettingResponse save(Long userId, SystemSettingRequest request) {
        Normalized normalized = normalize(request);
        SystemSetting setting = findByUserId(userId);
        if (setting == null) {
            setting = new SystemSetting();
            setting.setUserId(userId);
            fill(setting, normalized);
            settingMapper.insert(setting);
        } else {
            fill(setting, normalized);
            settingMapper.updateById(setting);
        }
        return new SystemSettingResponse(
                normalized.subjects(),
                normalized.defaultSubject(),
                normalized.musicId(),
                normalized.musicEnabled(),
                normalized.defaultPomodoroMinutes(),
                normalized.theme(),
                normalized.aiWrongQuestionSaveMode()
        );
    }

    private SystemSetting findByUserId(Long userId) {
        return settingMapper.selectOne(new LambdaQueryWrapper<SystemSetting>()
                .eq(SystemSetting::getUserId, userId));
    }

    private SystemSettingResponse defaults() {
        return new SystemSettingResponse(DEFAULT_SUBJECTS, "数学", "none", false, 25, "ink", "DRAFT_CONFIRM");
    }

    private void fill(SystemSetting setting, Normalized normalized) {
        setting.setSubjectsJson(writeSubjects(normalized.subjects()));
        setting.setDefaultSubject(normalized.defaultSubject());
        setting.setMusicId(normalized.musicId());
        setting.setMusicEnabled(normalized.musicEnabled());
        setting.setDefaultPomodoroMinutes(normalized.defaultPomodoroMinutes());
        setting.setTheme(normalized.theme());
        setting.setAiWrongQuestionSaveMode(normalized.aiWrongQuestionSaveMode());
    }

    private Normalized normalize(SystemSettingRequest request) {
        LinkedHashSet<String> uniqueSubjects = new LinkedHashSet<>();
        for (String raw : request.subjects()) {
            String subject = raw == null ? "" : raw.trim();
            if (!StringUtils.hasText(subject)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "科目不能为空");
            }
            if (subject.length() > 30) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "科目不能超过30个字符");
            }
            uniqueSubjects.add(subject);
        }
        if (uniqueSubjects.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "至少保留一个科目");
        }
        List<String> subjects = new ArrayList<>(uniqueSubjects);

        String defaultSubject = StringUtils.hasText(request.defaultSubject())
                ? request.defaultSubject().trim()
                : subjects.get(0);
        if (!subjects.contains(defaultSubject)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "默认科目必须存在于科目列表中");
        }
        if (!MUSIC_IDS.contains(request.musicId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "音乐选项不存在");
        }
        if (!THEMES.contains(request.theme())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "主题不存在");
        }
        String aiWrongMode = StringUtils.hasText(request.aiWrongQuestionSaveMode())
                ? request.aiWrongQuestionSaveMode()
                : "DRAFT_CONFIRM";
        if (!AI_WRONG_MODES.contains(aiWrongMode)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI错题保存模式不存在");
        }
        return new Normalized(subjects, defaultSubject, request.musicId(), request.musicEnabled(),
                request.defaultPomodoroMinutes(), request.theme(), aiWrongMode);
    }

    private SystemSettingResponse toResponse(SystemSetting setting) {
        List<String> subjects = readSubjects(setting.getSubjectsJson());
        String defaultSubject = StringUtils.hasText(setting.getDefaultSubject())
                ? setting.getDefaultSubject()
                : subjects.get(0);
        String musicId = MUSIC_IDS.contains(setting.getMusicId()) ? setting.getMusicId() : "none";
        boolean musicEnabled = !"none".equals(musicId) && Boolean.TRUE.equals(setting.getMusicEnabled());
        String aiWrongMode = StringUtils.hasText(setting.getAiWrongQuestionSaveMode())
                && AI_WRONG_MODES.contains(setting.getAiWrongQuestionSaveMode())
                ? setting.getAiWrongQuestionSaveMode()
                : "DRAFT_CONFIRM";
        return new SystemSettingResponse(subjects, defaultSubject, musicId,
                musicEnabled, setting.getDefaultPomodoroMinutes(), setting.getTheme(), aiWrongMode);
    }

    private String writeSubjects(List<String> subjects) {
        try {
            return objectMapper.writeValueAsString(subjects);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "系统设置序列化失败");
        }
    }

    private List<String> readSubjects(String json) {
        try {
            List<String> subjects = objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
            return subjects.isEmpty() ? DEFAULT_SUBJECTS : subjects;
        } catch (JsonProcessingException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "系统设置解析失败");
        }
    }

    private record Normalized(List<String> subjects, String defaultSubject, String musicId,
                              Boolean musicEnabled, Integer defaultPomodoroMinutes, String theme,
                              String aiWrongQuestionSaveMode) {
    }
}
