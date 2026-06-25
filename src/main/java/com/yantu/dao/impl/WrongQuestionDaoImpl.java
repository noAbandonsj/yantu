package com.yantu.dao.impl;

import com.yantu.dao.WrongQuestionDao;
import com.yantu.dto.PageResult;
import com.yantu.entity.WrongQuestion;
import com.yantu.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class WrongQuestionDaoImpl implements WrongQuestionDao {

    @Override
    public PageResult<WrongQuestion> findPage(
            Long userId, int page, int size, String subject, String masteryStatus, String keyword) {
        List<Object> params = new ArrayList<>();
        String whereClause = buildWhereClause(userId, subject, masteryStatus, keyword, params);
        long total = count(whereClause, params);
        List<WrongQuestion> items = new ArrayList<>();
        String sql = baseSelect() + " " + whereClause + " ORDER BY create_time DESC LIMIT ? OFFSET ?";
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
            throw new RuntimeException("查询错题失败", e);
        }
        return new PageResult<>(items, page, size, total);
    }

    @Override
    public WrongQuestion findByIdAndUserId(Long id, Long userId) {
        String sql = baseSelect() + " WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询错题失败", e);
        }
    }

    @Override
    public long insert(WrongQuestion question) {
        String sql = "INSERT INTO wrong_question "
                + "(user_id, subject, question_text, answer_text, analysis_text, image_path, difficulty, mastery_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, question.getUserId());
            ps.setString(2, question.getSubject());
            ps.setString(3, question.getQuestionText());
            ps.setString(4, question.getAnswerText());
            ps.setString(5, question.getAnalysisText());
            ps.setString(6, question.getImagePath());
            ps.setString(7, question.getDifficulty());
            ps.setString(8, question.getMasteryStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("新增错题失败", e);
        }
        throw new RuntimeException("新增错题失败，未获取到自增ID");
    }

    @Override
    public boolean update(WrongQuestion question) {
        String sql = "UPDATE wrong_question SET subject = ?, question_text = ?, answer_text = ?, "
                + "analysis_text = ?, image_path = ?, difficulty = ? WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, question.getSubject());
            ps.setString(2, question.getQuestionText());
            ps.setString(3, question.getAnswerText());
            ps.setString(4, question.getAnalysisText());
            ps.setString(5, question.getImagePath());
            ps.setString(6, question.getDifficulty());
            ps.setLong(7, question.getId());
            ps.setLong(8, question.getUserId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新错题失败", e);
        }
    }

    @Override
    public boolean deleteByIdAndUserId(Long id, Long userId) {
        String sql = "DELETE FROM wrong_question WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("删除错题失败", e);
        }
    }

    @Override
    public boolean updateMasteryStatus(Long id, Long userId, String masteryStatus) {
        String sql = "UPDATE wrong_question SET mastery_status = ? WHERE id = ? AND user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, masteryStatus);
            ps.setLong(2, id);
            ps.setLong(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新掌握状态失败", e);
        }
    }

    private String buildWhereClause(
            Long userId, String subject, String masteryStatus, String keyword, List<Object> params) {
        StringBuilder where = new StringBuilder("WHERE user_id = ?");
        params.add(userId);
        if (subject != null && !subject.isBlank()) {
            where.append(" AND subject = ?");
            params.add(subject.trim());
        }
        if (masteryStatus != null && !masteryStatus.isBlank()) {
            where.append(" AND mastery_status = ?");
            params.add(masteryStatus.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (question_text LIKE ? OR answer_text LIKE ? OR analysis_text LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        return where.toString();
    }

    private long count(String whereClause, List<Object> params) {
        String sql = "SELECT COUNT(*) FROM wrong_question " + whereClause;
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计错题数量失败", e);
        }
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private String baseSelect() {
        return "SELECT id, user_id, subject, question_text, answer_text, analysis_text, image_path, "
                + "difficulty, mastery_status, create_time, update_time FROM wrong_question";
    }

    private WrongQuestion mapRow(ResultSet rs) throws SQLException {
        WrongQuestion question = new WrongQuestion();
        question.setId(rs.getLong("id"));
        question.setUserId(rs.getLong("user_id"));
        question.setSubject(rs.getString("subject"));
        question.setQuestionText(rs.getString("question_text"));
        question.setAnswerText(rs.getString("answer_text"));
        question.setAnalysisText(rs.getString("analysis_text"));
        question.setImagePath(rs.getString("image_path"));
        question.setDifficulty(rs.getString("difficulty"));
        question.setMasteryStatus(rs.getString("mastery_status"));
        Timestamp createTime = rs.getTimestamp("create_time");
        if (createTime != null) {
            question.setCreateTime(createTime.toLocalDateTime());
        }
        Timestamp updateTime = rs.getTimestamp("update_time");
        if (updateTime != null) {
            question.setUpdateTime(updateTime.toLocalDateTime());
        }
        return question;
    }
}
