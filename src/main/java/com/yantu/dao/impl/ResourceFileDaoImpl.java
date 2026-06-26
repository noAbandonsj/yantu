package com.yantu.dao.impl;

import com.yantu.dao.ResourceFileDao;
import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import com.yantu.util.DbUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ResourceFileDaoImpl implements ResourceFileDao {

    @Override
    public PageResult<ResourceFile> findApprovedPage(int page, int size, String keyword, String fileType) {
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder("WHERE status = 'APPROVED'");
        appendKeywordFilter(where, params, keyword);
        appendFileTypeFilter(where, params, fileType);
        long total = count(where.toString(), params);
        List<ResourceFile> items = findPage(where.toString(), params, page, size);
        return new PageResult<>(items, page, size, total);
    }

    @Override
    public PageResult<ResourceFile> findByUploader(Long uploadUserId, int page, int size, String status) {
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder("WHERE upload_user_id = ?");
        params.add(uploadUserId);
        if (status != null && !status.isBlank()) {
            where.append(" AND status = ?");
            params.add(status.trim());
        }
        long total = count(where.toString(), params);
        List<ResourceFile> items = findPage(where.toString(), params, page, size);
        return new PageResult<>(items, page, size, total);
    }

    @Override
    public ResourceFile findById(Long id) {
        String sql = baseSelect() + " WHERE id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询资料失败", e);
        }
    }

    @Override
    public ResourceFile findByIdAndUploader(Long id, Long uploadUserId) {
        String sql = baseSelect() + " WHERE id = ? AND upload_user_id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, uploadUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询资料失败", e);
        }
    }

    @Override
    public long insert(Connection conn, ResourceFile resourceFile) {
        String sql = "INSERT INTO resource_file "
                + "(title, description, original_name, stored_name, file_path, file_size, file_type, "
                + "upload_user_id, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, resourceFile.getTitle());
            ps.setString(2, resourceFile.getDescription());
            ps.setString(3, resourceFile.getOriginalName());
            ps.setString(4, resourceFile.getStoredName());
            ps.setString(5, resourceFile.getFilePath());
            ps.setLong(6, resourceFile.getFileSize());
            ps.setString(7, resourceFile.getFileType());
            ps.setLong(8, resourceFile.getUploadUserId());
            ps.setString(9, resourceFile.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("新增资料失败", e);
        }
        throw new RuntimeException("新增资料失败，未获取到自增ID");
    }

    @Override
    public boolean deletePendingOrRejectedByIdAndUploader(Long id, Long uploadUserId) {
        String sql = "DELETE FROM resource_file "
                + "WHERE id = ? AND upload_user_id = ? AND status IN ('PENDING', 'REJECTED')";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, uploadUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("删除资料失败", e);
        }
    }

    @Override
    public boolean incrementDownloadCount(Long id) {
        String sql = "UPDATE resource_file SET download_count = download_count + 1 WHERE id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新下载次数失败", e);
        }
    }

    @Override
    public PageResult<ResourceFile> findAdminPage(int page, int size, String status) {
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder("WHERE 1=1");
        if (status != null && !status.isBlank()) {
            where.append(" AND status = ?");
            params.add(status.trim());
        }
        long total = count(where.toString(), params);
        List<ResourceFile> items = findPage(where.toString(), params, page, size);
        return new PageResult<>(items, page, size, total);
    }

    @Override
    public boolean updateReviewStatus(Long id, String status, String rejectReason,
                                      Long reviewUserId, LocalDateTime reviewTime) {
        String sql = "UPDATE resource_file SET status = ?, reject_reason = ?, "
                + "review_user_id = ?, review_time = ? WHERE id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, rejectReason);
            ps.setLong(3, reviewUserId);
            ps.setTimestamp(4, Timestamp.valueOf(reviewTime));
            ps.setLong(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新资料审核状态失败", e);
        }
    }

    private List<ResourceFile> findPage(String whereClause, List<Object> params, int page, int size) {
        List<ResourceFile> items = new ArrayList<>();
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
            throw new RuntimeException("查询资料列表失败", e);
        }
        return items;
    }

    private long count(String whereClause, List<Object> params) {
        String sql = "SELECT COUNT(*) FROM resource_file " + whereClause;
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计资料数量失败", e);
        }
    }

    private void appendKeywordFilter(StringBuilder where, List<Object> params, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return;
        }
        where.append(" AND (title LIKE ? OR description LIKE ? OR original_name LIKE ?)");
        String like = "%" + keyword.trim() + "%";
        params.add(like);
        params.add(like);
        params.add(like);
    }

    private void appendFileTypeFilter(StringBuilder where, List<Object> params, String fileType) {
        if (fileType == null || fileType.isBlank()) {
            return;
        }
        where.append(" AND file_type = ?");
        params.add(fileType.trim());
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private String baseSelect() {
        return "SELECT id, title, description, original_name, stored_name, file_path, file_size, file_type, "
                + "upload_user_id, status, reject_reason, review_user_id, review_time, download_count, "
                + "create_time, update_time FROM resource_file";
    }

    private ResourceFile mapRow(ResultSet rs) throws SQLException {
        ResourceFile resource = new ResourceFile();
        resource.setId(rs.getLong("id"));
        resource.setTitle(rs.getString("title"));
        resource.setDescription(rs.getString("description"));
        resource.setOriginalName(rs.getString("original_name"));
        resource.setStoredName(rs.getString("stored_name"));
        resource.setFilePath(rs.getString("file_path"));
        resource.setFileSize(rs.getLong("file_size"));
        resource.setFileType(rs.getString("file_type"));
        resource.setUploadUserId(rs.getLong("upload_user_id"));
        resource.setStatus(rs.getString("status"));
        resource.setRejectReason(rs.getString("reject_reason"));
        long reviewUserId = rs.getLong("review_user_id");
        if (!rs.wasNull()) {
            resource.setReviewUserId(reviewUserId);
        }
        Timestamp reviewTime = rs.getTimestamp("review_time");
        if (reviewTime != null) {
            resource.setReviewTime(reviewTime.toLocalDateTime());
        }
        int downloadCount = rs.getInt("download_count");
        if (!rs.wasNull()) {
            resource.setDownloadCount(downloadCount);
        }
        Timestamp createTime = rs.getTimestamp("create_time");
        if (createTime != null) {
            resource.setCreateTime(createTime.toLocalDateTime());
        }
        Timestamp updateTime = rs.getTimestamp("update_time");
        if (updateTime != null) {
            resource.setUpdateTime(updateTime.toLocalDateTime());
        }
        return resource;
    }

}
