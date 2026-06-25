package com.yantu.service;

import com.yantu.entity.Checkin;
import java.time.LocalDate;
import java.util.List;

public interface CheckinService {
    Checkin checkin(Long userId, String note);

    int countConsecutiveDays(Long userId);

    List<LocalDate> findRecentCheckinDates(Long userId, int limit);
}
