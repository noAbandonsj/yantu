package com.yantu.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResourceUploadRequest(@NotBlank String title,
                                    @NotBlank String category,
                                    @Size(max = 500) String description) {
}
