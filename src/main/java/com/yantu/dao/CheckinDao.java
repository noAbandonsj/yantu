package com.yantu.dao;

import com.yantu.entity.Checkin;
import java.time.LocalDate;
import java.util.List;

public interface CheckinDao {
    long insert(Checkin checkin);

    List<LocalDate> findRecentCheckinDates(Long userId, LocalDate endDate, int limit);
}
