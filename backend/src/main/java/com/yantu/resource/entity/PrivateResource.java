package com.yantu.resource.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("private_resource")
public class PrivateResource {
    private Long id;
    private Long userId;
    private String title;
    private String category;
    private String description;
    private String originalName;
    private String storagePath;
    private Long fileSize;
    private String fileType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
