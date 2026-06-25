package com.yantu.dao.impl;

import com.yantu.dao.StudyPlanDao;
import com.yantu.dto.PageResult;
import com.yantu.entity.StudyPlan;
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

public class StudyPlanDaoImpl implements StudyPlanDao {

    @Override
    public PageResult<StudyPlan> findPage(Long userId, int page, int size, String status, String subject) {
        List<Object> params = new ArrayList<>();
        String whereClause = buildWhereClause(userId, status, subject, params);
        long total = count(whereClause, params);
        List<StudyPlan> items = new ArrayList<>();
        String sql = "SELECT id, user_id, plan_name, subject, target_minutes_per_day, start_date, "
                + "target_date, status, remark, create_time, update_time FROM study_plan "
                + whereClause + " ORDER BY create_time DESC LIMIT ? OFFSET ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            ps.setInt(params.size() + 1, size);
            ps.setInt(params.size() + 2, (page - 1) * size);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询学习计划失败", e);
        }
        return new PageResult<>(items, page, size, total);
    }

    @Override
    public StudyPlan findByIdAndUserId(Long id, Long userId) {
        String sql = "SELECT id, user_id, plan_name, subject, target_minutes_per_day, start_date, "
                + "target_date, status, remark, create_time, update_time "
                + "FROM study_plan WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询学习计划失败", e);
        }
    }

    @Override
    public long insert(StudyPlan plan) {
        String sql = "INSERT INTO study_plan "
                + "(user_id, plan_name, subject, target_minutes_per_day, start_date, target_date, status, remark) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, plan.getUserId());
            ps.setString(2, plan.getPlanName());
            ps.setString(3, plan.getSubject());
            ps.setInt(4, plan.getTargetMinutesPerDay());
            ps.setDate(5, Date.valueOf(plan.getStartDate()));
            ps.setDate(6, Date.valueOf(plan.getTargetDate()));
            ps.setString(7, plan.getStatus());
            ps.setString(8, plan.getRemark());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("新增学习计划失败", e);
        }
        throw new RuntimeException("新增学习计划失败，未获取到自增ID");
    }

    @Override
    public boolean update(StudyPlan plan) {
        String sql = "UPDATE study_plan SET plan_name = ?, subject = ?, target_minutes_per_day = ?, "
                + "start_date = ?, target_date = ?, remark = ? WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, plan.getPlanName());
            ps.setString(2, plan.getSubject());
            ps.setInt(3, plan.getTargetMinutesPerDay());
            ps.setDate(4, Date.valueOf(plan.getStartDate()));
            ps.setDate(5, Date.valueOf(plan.getTargetDate()));
            ps.setString(6, plan.getRemark());
            ps.setLong(7, plan.getId());
            ps.setLong(8, plan.getUserId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新学习计划失败", e);
        }
    }

    @Override
    public boolean deleteByIdAndUserId(Long id, Long userId) {
        String sql = "DELETE FROM study_plan WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("删除学习计划失败", e);
        }
    }

    @Override
    public boolean updateStatus(Long id, Long userId, String status) {
        String sql = "UPDATE study_plan SET status = ? WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, id);
            ps.setLong(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新学习计划状态失败", e);
        }
    }

    @Override
    public int sumCompletedMinutes(Long userId, Long planId, LocalDate startDate, LocalDate endDate) {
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

    @Override
    public List<StudyPlan> findActivePlansByUserId(Long userId) {
        String sql = "SELECT id, user_id, plan_name, subject, target_minutes_per_day, start_date, "
                + "target_date, status, remark, create_time, update_time "
                + "FROM study_plan WHERE user_id = ? AND status = 'ACTIVE' ORDER BY create_time DESC";
        List<StudyPlan> plans = new ArrayList<>();
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    plans.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询有效学习计划失败", e);
        }
        return plans;
    }

    private String buildWhereClause(Long userId, String status, String subject, List<Object> params) {
        StringBuilder where = new StringBuilder("WHERE user_id = ?");
        params.add(userId);
        if (status != null && !status.isBlank()) {
            where.append(" AND status = ?");
            params.add(status.trim());
        }
        if (subject != null && !subject.isBlank()) {
            where.append(" AND subject = ?");
            params.add(subject.trim());
        }
        return where.toString();
    }

    private long count(String whereClause, List<Object> params) {
        String sql = "SELECT COUNT(*) FROM study_plan " + whereClause;
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计学习计划数量失败", e);
        }
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private StudyPlan mapRow(ResultSet rs) throws SQLException {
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
