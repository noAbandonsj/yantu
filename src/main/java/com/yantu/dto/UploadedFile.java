package com.yantu.dto;

import java.util.Arrays;

public class UploadedFile {
    private final String originalName;
    private final String contentType;
    private final long size;
    private final byte[] content;

    public UploadedFile(String originalName, String contentType, long size, byte[] content) {
        this.originalName = originalName;
        this.contentType = contentType;
        this.size = size;
        this.content = content == null ? new byte[0] : Arrays.copyOf(content, content.length);
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }

    public byte[] getContent() {
        return Arrays.copyOf(content, content.length);
    }

    public boolean isEmpty() {
        return originalName == null || originalName.isBlank() || size <= 0 || content.length == 0;
    }
}
