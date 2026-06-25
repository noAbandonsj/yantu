package com.yantu.dao.impl;

import com.yantu.dao.StatisticsDao;
import com.yantu.entity.StudyPlan;
import com.yantu.util.DbUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StatisticsDaoImpl implements StatisticsDao {

    @Override
    public int sumCompletedMinutes(Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive) {
        String sql = "SELECT COALESCE(SUM(duration_minutes), 0) FROM study_record "
                + "WHERE user_id = ? AND status = 'COMPLETED' AND start_time >= ? AND start_time < ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setTimestamp(2, Timestamp.valueOf(startInclusive));
            ps.setTimestamp(3, Timestamp.valueOf(endExclusive));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计学习时长失败", e);
        }
    }

    @Override
    public Map<LocalDate, Integer> sumCompletedMinutesByDate(Long userId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT DATE(start_time) AS study_date, COALESCE(SUM(duration_minutes), 0) AS minutes "
                + "FROM study_record "
                + "WHERE user_id = ? AND status = 'COMPLETED' AND start_time >= ? AND start_time < ? "
                + "GROUP BY DATE(start_time) ORDER BY study_date";
        Map<LocalDate, Integer> result = new LinkedHashMap<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setTimestamp(2, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("study_date");
                    if (date != null) {
                        result.put(date.toLocalDate(), rs.getInt("minutes"));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("按日期统计学习时长失败", e);
        }
        return result;
    }

    @Override
    public Map<String, Integer> sumCompletedMinutesBySubject(
            Long userId, LocalDateTime startInclusive, LocalDateTime endExclusive) {
        String sql = "SELECT subject, COALESCE(SUM(duration_minutes), 0) AS minutes FROM study_record "
                + "WHERE user_id = ? AND status = 'COMPLETED' AND start_time >= ? AND start_time < ? "
                + "GROUP BY subject ORDER BY minutes DESC, subject ASC";
        Map<String, Integer> result = new LinkedHashMap<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setTimestamp(2, Timestamp.valueOf(startInclusive));
            ps.setTimestamp(3, Timestamp.valueOf(endExclusive));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString("subject"), rs.getInt("minutes"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("按科目统计学习时长失败", e);
        }
        return result;
    }

    @Override
    public List<LocalDate> findCheckinDates(Long userId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT checkin_date FROM checkin "
                + "WHERE user_id = ? AND checkin_date >= ? AND checkin_date <= ? ORDER BY checkin_date";
        List<LocalDate> dates = new ArrayList<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setDate(2, Date.valueOf(startDate));
            ps.setDate(3, Date.valueOf(endDate));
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

    @Override
    public List<StudyPlan> findPlansByUserId(Long userId) {
        String sql = "SELECT id, user_id, plan_name, subject, target_minutes_per_day, start_date, "
                + "target_date, status, remark, create_time, update_time "
                + "FROM study_plan WHERE user_id = ? ORDER BY create_time DESC";
        List<StudyPlan> plans = new ArrayList<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    plans.add(mapPlan(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询学习计划统计失败", e);
        }
        return plans;
    }

    @Override
    public int sumPlanCompletedMinutes(Long userId, Long planId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT COALESCE(SUM(duration_minutes), 0) FROM study_record "
                + "WHERE user_id = ? AND plan_id = ? AND status = 'COMPLETED' "
                + "AND start_time >= ? AND start_time < ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, planId);
            ps.setTimestamp(3, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(4, Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计计划完成分钟失败", e);
        }
    }

    private StudyPlan mapPlan(ResultSet rs) throws SQLException {
        StudyPlan plan = new StudyPlan();
        plan.setId(rs.getLong("id"));
        plan.setUserId(rs.getLong("user_id"));
        plan.setPlanName(rs.getString("plan_name"));
        plan.setSubject(rs.getString("subject"));
        plan.setTargetMinutesPerDay(rs.getInt("target_minutes_per_day"));
        plan.setStartDate(rs.getDate("start_date").toLocalDate());
        plan.setTargetDate(rs.getDate("target_date").toLocalDate());
        plan.setStatus(rs.getString("status"));
        plan.setRemark(rs.getString("remark"));
        Timestamp createTime = rs.getTimestamp("create_time");
        if (createTime != null) {
            plan.setCreateTime(createTime.toLocalDateTime());
        }
        Timestamp updateTime = rs.getTimestamp("update_time");
        if (updateTime != null) {
            plan.setUpdateTime(updateTime.toLocalDateTime());
        }
        return plan;
    }
}
