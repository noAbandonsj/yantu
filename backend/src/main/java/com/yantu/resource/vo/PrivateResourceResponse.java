package com.yantu.resource.vo;

import java.time.LocalDateTime;

public record PrivateResourceResponse(Long id, String title, String category, String description,
                                      String originalName, Long fileSize, String fileType,
                                      String publishStatus, String rejectReason,
                                      LocalDateTime createdAt) {
}
