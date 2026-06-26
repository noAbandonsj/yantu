package com.yantu.common.api;

import java.util.List;

public record PageResponse<T>(List<T> records, long page, long size, long total) {
    public long totalPages() {
        return size <= 0 ? 0 : (total + size - 1) / size;
    }
}
