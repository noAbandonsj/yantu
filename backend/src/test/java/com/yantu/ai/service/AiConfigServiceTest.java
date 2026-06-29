package com.yantu.ai.service;

import com.yantu.ai.dto.AiConfigRequest;
import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.mapper.AiConfigMapper;
import com.yantu.ai.vo.AiConfigResponse;
import com.yantu.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiConfigServiceTest {
    @Test
    void savesConfigWithPlaintextKeyAndMaskedKey() {
        AiConfigMapper mapper = mock(AiConfigMapper.class);
        AiConfigService service = new AiConfigService(mapper);
        AiConfigRequest request = new AiConfigRequest(true, "OPENAI_COMPATIBLE",
                "https://api.example.com", "sk-test-abcdef", "gpt-4.1-mini", "gpt-4.1-mini", 60, 5);

        AiConfigResponse response = service.save(99L, request);

        ArgumentCaptor<AiConfig> captor = ArgumentCaptor.forClass(AiConfig.class);
        verify(mapper).insert(captor.capture());
        assertThat(captor.getValue().getApiKey()).isEqualTo("sk-test-abcdef");
        assertThat(captor.getValue().getUpdatedBy()).isEqualTo(99L);
        assertThat(response.apiKeyMask()).isEqualTo("sk-****cdef");
    }

    @Test
    void preservesExistingKeyWhenApiKeyLeftBlank() {
        AiConfig existing = new AiConfig();
        existing.setId(1L);
        existing.setEnabled(true);
        existing.setBaseUrl("https://api.example.com");
        existing.setApiKey("sk-kept-secret");
        existing.setApiKeyMask("sk-****cret");
        existing.setTextModel("gpt-4.1-mini");
        existing.setVisionModel("gpt-4.1-mini");
        AiConfigMapper mapper = mock(AiConfigMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(existing));
        AiConfigService service = new AiConfigService(mapper);
        AiConfigRequest request = new AiConfigRequest(true, "OPENAI_COMPATIBLE",
                "https://api.example.com", null, "gpt-4.1-mini", "gpt-4.1-mini", 60, 5);

        service.save(99L, request);

        ArgumentCaptor<AiConfig> captor = ArgumentCaptor.forClass(AiConfig.class);
        verify(mapper).updateById(captor.capture());
        assertThat(captor.getValue().getApiKey()).isEqualTo("sk-kept-secret");
    }

    @Test
    void returnsMaskedConfigOnly() {
        AiConfig config = new AiConfig();
        config.setId(1L);
        config.setEnabled(true);
        config.setProvider("OPENAI_COMPATIBLE");
        config.setBaseUrl("https://api.example.com");
        config.setApiKeyMask("sk-****cdef");
        config.setTextModel("gpt-4.1-mini");
        config.setVisionModel("gpt-4.1-mini");
        config.setTimeoutSeconds(60);
        config.setMaxImageSizeMb(5);
        AiConfigMapper mapper = mock(AiConfigMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(config));

        AiConfigResponse response = new AiConfigService(mapper).get();

        assertThat(response.apiKeyMask()).isEqualTo("sk-****cdef");
        assertThat(response.baseUrl()).isEqualTo("https://api.example.com");
    }

    @Test
    void disabledConfigDoesNotRequireApiKey() {
        AiConfigMapper mapper = mock(AiConfigMapper.class);
        AiConfigService service = new AiConfigService(mapper);
        AiConfigRequest request = new AiConfigRequest(false, "OPENAI_COMPATIBLE",
                "", "", "", "", 60, 5);

        AiConfigResponse response = service.save(99L, request);

        assertThat(response.enabled()).isFalse();
    }

    @Test
    void requireEnabledRejectsDisabledConfig() {
        AiConfigMapper mapper = mock(AiConfigMapper.class);
        AiConfig config = new AiConfig();
        config.setEnabled(false);
        when(mapper.selectList(any())).thenReturn(List.of(config));
        AiConfigService service = new AiConfigService(mapper);

        assertThatThrownBy(service::requireEnabled)
                .isInstanceOf(BusinessException.class)
                .hasMessage("AI暂不可用");
    }
}
