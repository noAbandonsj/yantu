package com.yantu.wrong.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record WrongQuestionResponse(Long id, String subject, String title, String content, String answer,
                                    String analysis, String imageUrl, String masteryStatus, String difficulty,
                                    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime createdAt) {
}
