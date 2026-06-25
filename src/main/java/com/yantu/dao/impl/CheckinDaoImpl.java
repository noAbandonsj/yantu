package com.yantu.dao.impl;

import com.yantu.dao.CheckinDao;
import com.yantu.entity.Checkin;
import com.yantu.exception.BusinessException;
import com.yantu.util.DbUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CheckinDaoImpl implements CheckinDao {

    @Override
    public long insert(Checkin checkin) {
        String sql = "INSERT INTO checkin (user_id, checkin_date, checkin_time, note) VALUES (?, ?, ?, ?)";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, checkin.getUserId());
            ps.setDate(2, Date.valueOf(checkin.getCheckinDate()));
            ps.setTimestamp(3, Timestamp.valueOf(checkin.getCheckinTime()));
            ps.setString(4, checkin.getNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        } catch (SQLException e) {
            if ("23000".equals(e.getSQLState())) {
                throw new BusinessException("CHECKIN_DUPLICATE", "今天已经打卡", 409);
            }
            throw new RuntimeException("新增打卡失败", e);
        }
        throw new RuntimeException("新增打卡失败，未获取到自增ID");
    }

    @Override
    public List<LocalDate> findRecentCheckinDates(Long userId, LocalDate endDate, int limit) {
        String sql = "SELECT checkin_date FROM checkin WHERE user_id = ? AND checkin_date <= ? "
                + "ORDER BY checkin_date DESC LIMIT ?";
        List<LocalDate> dates = new ArrayList<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setDate(2, Date.valueOf(endDate));
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    dates.add(rs.getDate("checkin_date").toLocalDate());
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询打卡日期失败", e);
        }
        return dates;
    }
}
