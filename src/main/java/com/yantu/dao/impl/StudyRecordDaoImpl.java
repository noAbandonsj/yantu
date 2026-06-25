package com.yantu.dao.impl;

import com.yantu.dao.StudyRecordDao;
import com.yantu.entity.StudyRecord;
import com.yantu.exception.NotFoundException;
import com.yantu.util.DbUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class StudyRecordDaoImpl implements StudyRecordDao {

    @Override
    public void lockUserForUpdate(Connection conn, Long userId) {
        String sql = "SELECT id FROM app_user WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException("用户不存在");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("锁定用户失败", e);
        }
    }

    @Override
    public int cancelStaleRunningRecords(
            Connection conn, Long userId, LocalDateTime beforeTime, LocalDateTime cancelledAt) {
        String sql = "UPDATE study_record SET status = 'CANCELLED', end_time = ?, duration_minutes = 0 "
                + "WHERE user_id = ? AND record_type = 'POMODORO' AND status = 'RUNNING' AND start_time < ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(cancelledAt));
            ps.setLong(2, userId);
            ps.setTimestamp(3, Timestamp.valueOf(beforeTime));
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("取消过期番茄钟失败", e);
        }
    }

    @Override
    public StudyRecord findRunningByUserIdForUpdate(Connection conn, Long userId) {
        String sql = baseSelect()
                + " WHERE user_id = ? AND status = 'RUNNING' ORDER BY start_time DESC LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询运行中学习记录失败", e);
        }
    }

    @Override
    public StudyRecord findRunningByUserId(Long userId) {
        String sql = baseSelect()
                + " WHERE user_id = ? AND status = 'RUNNING' ORDER BY start_time DESC LIMIT 1";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询运行中学习记录失败", e);
        }
    }

    @Override
    public long insert(Connection conn, StudyRecord record) {
        String sql = "INSERT INTO study_record "
                + "(user_id, plan_id, subject, record_type, status, planned_minutes, start_time, "
                + "end_time, duration_minutes, note) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindRecordForInsert(ps, record);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("新增学习记录失败", e);
        }
        throw new RuntimeException("新增学习记录失败，未获取到自增ID");
    }

    @Override
    public boolean completeRunning(Connection conn, Long id, Long userId, LocalDateTime endTime, int durationMinutes) {
        String sql = "UPDATE study_record SET status = 'COMPLETED', end_time = ?, duration_minutes = ? "
                + "WHERE id = ? AND user_id = ? AND status = 'RUNNING'";
        return updateRunning(conn, sql, id, userId, endTime, durationMinutes);
    }

    @Override
    public boolean cancelRunning(Connection conn, Long id, Long userId, LocalDateTime endTime, int durationMinutes) {
        String sql = "UPDATE study_record SET status = 'CANCELLED', end_time = ?, duration_minutes = ? "
                + "WHERE id = ? AND user_id = ? AND status = 'RUNNING'";
        return updateRunning(conn, sql, id, userId, endTime, durationMinutes);
    }

    @Override
    public long insertManual(StudyRecord record) {
        try (Connection conn = DbUtil.getConnection()) {
            return insert(conn, record);
        } catch (SQLException e) {
            throw new RuntimeException("新增手工学习记录失败", e);
        }
    }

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
    public List<StudyRecord> findRecentByUserId(Long userId, int limit) {
        String sql = baseSelect() + " WHERE user_id = ? ORDER BY start_time DESC LIMIT ?";
        List<StudyRecord> records = new ArrayList<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    records.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询最近学习记录失败", e);
        }
        return records;
    }

    @Override
    public List<LocalDate> findCompletedRecordDates(Long userId, LocalDate startDate, LocalDate endDate) {
        String sql = "SELECT DISTINCT DATE(start_time) AS record_date FROM study_record "
                + "WHERE user_id = ? AND status = 'COMPLETED' AND start_time >= ? AND start_time < ? "
                + "ORDER BY record_date DESC";
        List<LocalDate> dates = new ArrayList<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setTimestamp(2, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("record_date");
                    if (date != null) {
                        dates.add(date.toLocalDate());
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询学习记录日期失败", e);
        }
        return dates;
    }

    private boolean updateRunning(
            Connection conn, String sql, Long id, Long userId, LocalDateTime endTime, int durationMinutes) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(endTime));
            ps.setInt(2, durationMinutes);
            ps.setLong(3, id);
            ps.setLong(4, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新学习记录失败", e);
        }
    }

    private void bindRecordForInsert(PreparedStatement ps, StudyRecord record) throws SQLException {
        ps.setLong(1, record.getUserId());
        if (record.getPlanId() == null) {
            ps.setNull(2, Types.BIGINT);
        } else {
            ps.setLong(2, record.getPlanId());
        }
        ps.setString(3, record.getSubject());
        ps.setString(4, record.getRecordType());
        ps.setString(5, record.getStatus());
        if (record.getPlannedMinutes() == null) {
            ps.setNull(6, Types.INTEGER);
        } else {
            ps.setInt(6, record.getPlannedMinutes());
        }
        ps.setTimestamp(7, Timestamp.valueOf(record.getStartTime()));
        if (record.getEndTime() == null) {
            ps.setNull(8, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(8, Timestamp.valueOf(record.getEndTime()));
        }
        if (record.getDurationMinutes() == null) {
            ps.setNull(9, Types.INTEGER);
        } else {
            ps.setInt(9, record.getDurationMinutes());
        }
        ps.setString(10, record.getNote());
    }

    private String baseSelect() {
        return "SELECT id, user_id, plan_id, subject, record_type, status, planned_minutes, "
                + "start_time, end_time, duration_minutes, note, create_time, update_time FROM study_record";
    }

    private StudyRecord mapRow(ResultSet rs) throws SQLException {
        StudyRecord record = new StudyRecord();
        record.setId(rs.getLong("id"));
        record.setUserId(rs.getLong("user_id"));
        long planId = rs.getLong("plan_id");
        if (!rs.wasNull()) {
            record.setPlanId(planId);
        }
        record.setSubject(rs.getString("subject"));
        record.setRecordType(rs.getString("record_type"));
        record.setStatus(rs.getString("status"));
        int plannedMinutes = rs.getInt("planned_minutes");
        if (!rs.wasNull()) {
            record.setPlannedMinutes(plannedMinutes);
        }
        record.setStartTime(rs.getTimestamp("start_time").toLocalDateTime());
        Timestamp endTime = rs.getTimestamp("end_time");
        if (endTime != null) {
            record.setEndTime(endTime.toLocalDateTime());
        }
        int durationMinutes = rs.getInt("duration_minutes");
        if (!rs.wasNull()) {
            record.setDurationMinutes(durationMinutes);
        }
        record.setNote(rs.getString("note"));
        Timestamp createTime = rs.getTimestamp("create_time");
        if (createTime != null) {
            record.setCreateTime(createTime.toLocalDateTime());
        }
        Timestamp updateTime = rs.getTimestamp("update_time");
        if (updateTime != null) {
            record.setUpdateTime(updateTime.toLocalDateTime());
        }
        return record;
    }
}
