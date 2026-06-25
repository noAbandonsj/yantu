package com.yantu.service.impl;

import com.yantu.dao.CheckinDao;
import com.yantu.dao.impl.CheckinDaoImpl;
import com.yantu.entity.Checkin;
import com.yantu.exception.ValidationException;
import com.yantu.service.CheckinService;
import com.yantu.util.DateTimeUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public class CheckinServiceImpl implements CheckinService {
    private final CheckinDao checkinDao;
    private final Supplier<LocalDate> todaySupplier;
    private final Supplier<LocalDateTime> nowSupplier;

    public CheckinServiceImpl() {
        this(new CheckinDaoImpl(), DateTimeUtil::today, DateTimeUtil::now);
    }

    public CheckinServiceImpl(
            CheckinDao checkinDao, Supplier<LocalDate> todaySupplier, Supplier<LocalDateTime> nowSupplier) {
        this.checkinDao = checkinDao;
        this.todaySupplier = todaySupplier;
        this.nowSupplier = nowSupplier;
    }

    @Override
    public Checkin checkin(Long userId, String note) {
        validateNote(note);
        Checkin checkin = new Checkin();
        checkin.setUserId(userId);
        checkin.setCheckinDate(todaySupplier.get());
        checkin.setCheckinTime(nowSupplier.get());
        checkin.setNote(note == null || note.isBlank() ? null : note.trim());
        long id = checkinDao.insert(checkin);
        checkin.setId(id);
        return checkin;
    }

    @Override
    public int countConsecutiveDays(Long userId) {
        LocalDate today = todaySupplier.get();
        Set<LocalDate> dates = new HashSet<>(checkinDao.findRecentCheckinDates(userId, today, 366));
        int count = 0;
        LocalDate cursor = today;
        while (dates.contains(cursor)) {
            count++;
            cursor = cursor.minusDays(1);
        }
        return count;
    }

    @Override
    public List<LocalDate> findRecentCheckinDates(Long userId, int limit) {
        return checkinDao.findRecentCheckinDates(userId, todaySupplier.get(), limit);
    }

    private void validateNote(String note) {
        if (note != null && note.trim().length() > 200) {
            throw new ValidationException("打卡备注不能超过 200 字");
        }
    }
}
