package com.yantu.wrong.vo;

public record WrongQuestionResponse(Long id, String subject, String title, String content, String answer,
                                    String analysis, String imageUrl, String masteryStatus, String difficulty) {
}
