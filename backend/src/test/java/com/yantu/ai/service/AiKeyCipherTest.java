package com.yantu.ai.service;

import com.yantu.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiKeyCipherTest {
    @Test
    void encryptsAndDecryptsApiKey() {
        AiKeyCipher cipher = new AiKeyCipher("0123456789abcdef0123456789abcdef");

        String encrypted = cipher.encrypt("sk-test-1234");

        assertThat(encrypted).isNotEqualTo("sk-test-1234");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("sk-test-1234");
    }

    @Test
    void rejectsEncryptionWithoutConfiguredKey() {
        AiKeyCipher cipher = new AiKeyCipher("");

        assertThatThrownBy(() -> cipher.encrypt("sk-test"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("AI配置密钥未设置");
    }
}
