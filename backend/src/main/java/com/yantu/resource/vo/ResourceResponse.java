package com.yantu.resource.vo;

public record ResourceResponse(Long id, String title, String category, String description, String originalName,
                               Long fileSize, String fileType, String status, String rejectReason, Integer downloadCount) {
}
