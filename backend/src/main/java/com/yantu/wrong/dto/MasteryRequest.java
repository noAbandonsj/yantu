package com.yantu.wrong.dto;

import jakarta.validation.constraints.Pattern;

public record MasteryRequest(@Pattern(regexp = "UNREVIEWED|REVIEWING|MASTERED") String masteryStatus) {
}
