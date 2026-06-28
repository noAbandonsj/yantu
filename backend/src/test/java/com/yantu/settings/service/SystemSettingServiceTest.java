package com.yantu.settings.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.entity.SystemSetting;
import com.yantu.settings.mapper.SystemSettingMapper;
import com.yantu.settings.vo.SystemSettingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class SystemSettingServiceTest {
    @Mock
    private SystemSettingMapper settingMapper;

    private SystemSettingService service;

    @BeforeEach
    void setUp() {
        service = new SystemSettingService(settingMapper, new ObjectMapper());
    }

    @Test
    void returnsDefaultsWhenUserHasNoSettings() {
        when(settingMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        SystemSettingResponse response = service.get(9L);

        assertThat(response.subjects()).containsExactly("数学", "英语", "政治", "专业课");
        assertThat(response.defaultSubject()).isEqualTo("数学");
        assertThat(response.musicId()).isEqualTo("none");
        assertThat(response.musicEnabled()).isFalse();
        assertThat(response.defaultPomodoroMinutes()).isEqualTo(25);
        assertThat(response.theme()).isEqualTo("ink");
        assertThat(response.aiWrongQuestionSaveMode()).isEqualTo("DRAFT_CONFIRM");
    }

    @Test
    void savesNormalizedSettingsForCurrentUser() {
        when(settingMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        SystemSettingRequest request = new SystemSettingRequest(
                List.of(" 数学 ", "英语", "数学"),
                "数学",
                "piano_spirited_away",
                true,
                45,
                "night",
                "AUTO_SAVE"
        );

        SystemSettingResponse response = service.save(7L, request);

        ArgumentCaptor<SystemSetting> captor = ArgumentCaptor.forClass(SystemSetting.class);
        verify(settingMapper).insert(captor.capture());
        SystemSetting saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(7L);
        assertThat(saved.getSubjectsJson()).isEqualTo("[\"数学\",\"英语\"]");
        assertThat(response.subjects()).containsExactly("数学", "英语");
        assertThat(response.defaultSubject()).isEqualTo("数学");
        assertThat(response.musicId()).isEqualTo("piano_spirited_away");
        assertThat(response.musicEnabled()).isTrue();
        assertThat(response.defaultPomodoroMinutes()).isEqualTo(45);
        assertThat(response.theme()).isEqualTo("night");
        assertThat(response.aiWrongQuestionSaveMode()).isEqualTo("AUTO_SAVE");
    }

    @Test
    void normalizesUnsupportedStoredMusicToNone() {
        SystemSetting setting = new SystemSetting();
        setting.setSubjectsJson("[\"数学\"]");
        setting.setDefaultSubject("数学");
        setting.setMusicId("rain");
        setting.setMusicEnabled(true);
        setting.setDefaultPomodoroMinutes(25);
        setting.setTheme("ink");
        when(settingMapper.selectOne(any(Wrapper.class))).thenReturn(setting);

        SystemSettingResponse response = service.get(7L);

        assertThat(response.musicId()).isEqualTo("none");
        assertThat(response.musicEnabled()).isFalse();
    }

    @Test
    void rejectsDefaultSubjectOutsideSubjectList() {
        SystemSettingRequest request = new SystemSettingRequest(
                List.of("数学", "英语"),
                "政治",
                "none",
                false,
                25,
                "ink",
                "DRAFT_CONFIRM"
        );

        assertThatThrownBy(() -> service.save(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("默认科目必须存在于科目列表中");
    }

    @Test
    void rejectsIllegalMusicId() {
        SystemSettingRequest request = validRequest("bad-music", "ink");

        assertThatThrownBy(() -> service.save(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("音乐选项不存在");
    }

    @Test
    void rejectsIllegalTheme() {
        SystemSettingRequest request = validRequest("none", "blue");

        assertThatThrownBy(() -> service.save(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("主题不存在");
    }

    @Test
    void rejectsUnknownAiWrongQuestionSaveMode() {
        SystemSettingRequest request = new SystemSettingRequest(
                List.of("数学"),
                "数学",
                "none",
                false,
                25,
                "ink",
                "DIRECT_WRITE"
        );

        assertThatThrownBy(() -> service.save(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("AI错题保存模式不存在");
    }

    private SystemSettingRequest validRequest(String musicId, String theme) {
        return new SystemSettingRequest(List.of("数学"), "数学", musicId, false, 25, theme, "DRAFT_CONFIRM");
    }
}
