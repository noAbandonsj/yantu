package com.yantu.resource.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("resource")
public class Resource {
    private Long id;
    private String title;
    private String category;
    private String description;
    private String originalName;
    private String storagePath;
    private Long fileSize;
    private String fileType;
    private Long uploaderId;
    private String status;
    private String rejectReason;
    private Long reviewerId;
    private LocalDateTime reviewedAt;
    private Long sourcePrivateResourceId;
    private Integer downloadCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
