package com.yantu.wrong.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record WrongQuestionRequest(@NotBlank String subject, @NotBlank String title,
                                   String content, String answer, String analysis,
                                   @Pattern(regexp = "EASY|MEDIUM|HARD") String difficulty) {
}
