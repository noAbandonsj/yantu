package com.yantu.resource.vo;

import java.time.LocalDateTime;

public record ResourceResponse(Long id, String title, String category, String description, String originalName,
                               Long fileSize, String fileType, Long uploaderId, String status, String rejectReason,
                               Integer downloadCount, LocalDateTime createdAt) {
}
