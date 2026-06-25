package com.yantu.tx;

import com.yantu.util.DbUtil;
import java.sql.Connection;
import java.sql.SQLException;

public class JdbcTransactionExecutor implements TransactionExecutor {

    @Override
    public <T> T execute(TransactionCallback<T> callback) {
        try (Connection conn = DbUtil.getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = callback.execute(conn);
                conn.commit();
                return result;
            } catch (Exception e) {
                rollback(conn);
                if (e instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new RuntimeException("数据库事务执行失败", e);
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException e) {
            throw new RuntimeException("数据库事务执行失败", e);
        }
    }

    private void rollback(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException e) {
            throw new RuntimeException("数据库事务回滚失败", e);
        }
    }
}
