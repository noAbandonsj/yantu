package com.yantu.ai.service;

import com.yantu.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class AiKeyCipher {
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final String configKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public AiKeyCipher(@Value("${yantu.ai.config-key:}") String configKey) {
        this.configKey = configKey == null ? "" : configKey;
    }

    public String encrypt(String plainText) {
        if (!StringUtils.hasText(plainText)) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] payload = ByteBuffer.allocate(iv.length + encrypted.length)
                    .put(iv)
                    .put(encrypted)
                    .array();
            return Base64.getEncoder().encodeToString(payload);
        } catch (GeneralSecurityException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "AI密钥加密失败");
        }
    }

    public String decrypt(String encryptedText) {
        if (!StringUtils.hasText(encryptedText)) {
            return null;
        }
        try {
            byte[] payload = Base64.getDecoder().decode(encryptedText);
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] iv = new byte[IV_BYTES];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException | GeneralSecurityException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI密钥解密失败");
        }
    }

    private SecretKeySpec key() {
        if (!StringUtils.hasText(configKey)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI配置密钥未设置");
        }
        byte[] bytes = configKey.getBytes(StandardCharsets.UTF_8);
        if (bytes.length != 32) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI配置密钥长度必须为32字节");
        }
        return new SecretKeySpec(bytes, "AES");
    }
}
