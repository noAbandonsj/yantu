package com.yantu.resource.dto;

import jakarta.validation.constraints.Pattern;

public record ResourceStatusRequest(@Pattern(regexp = "APPROVED|REJECTED|OFFLINE") String status,
                                    String rejectReason) {
}
