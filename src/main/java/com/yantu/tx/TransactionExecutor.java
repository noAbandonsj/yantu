package com.yantu.tx;

public interface TransactionExecutor {
    <T> T execute(TransactionCallback<T> callback);
}
