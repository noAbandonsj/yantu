package com.yantu.wrong.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wrong_question")
public class WrongQuestion {
    private Long id;
    private Long userId;
    private String subject;
    private String title;
    private String content;
    private String answer;
    private String analysis;
    private String imageUrl;
    private String masteryStatus;
    private String difficulty;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
