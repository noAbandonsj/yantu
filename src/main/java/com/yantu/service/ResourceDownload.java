package com.yantu.service;

import java.util.Arrays;

public class ResourceDownload {
    private final String originalName;
    private final String contentType;
    private final byte[] content;

    public ResourceDownload(String originalName, String contentType, byte[] content) {
        this.originalName = originalName;
        this.contentType = contentType;
        this.content = content == null ? new byte[0] : Arrays.copyOf(content, content.length);
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getContent() {
        return Arrays.copyOf(content, content.length);
    }
}
