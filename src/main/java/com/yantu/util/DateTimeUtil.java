package com.yantu.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public final class DateTimeUtil {
    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Shanghai");

    private DateTimeUtil() {
    }

    public static LocalDate today() {
        return LocalDate.now(DEFAULT_ZONE);
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(DEFAULT_ZONE);
    }
}
