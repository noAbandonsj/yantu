package com.yantu.study.dto;

import jakarta.validation.constraints.Size;

public record CheckinRequest(@Size(max = 200) String remark) {
}
