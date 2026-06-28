package com.yantu.ai.service;

import com.yantu.common.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@Component
public class AiToolExecutionContext {
    private final ThreadLocal<Context> holder = new ThreadLocal<>();

    public <T> Outcome<T> execute(Long userId, String imagePath, Supplier<T> action) {
        Context context = new Context(userId, imagePath);
        holder.set(context);
        try {
            T value = action.get();
            return new Outcome<>(value, List.copyOf(context.toolResults()));
        } finally {
            holder.remove();
        }
    }

    public Current current() {
        Context context = holder.get();
        if (context == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "AI工具上下文不存在");
        }
        return new Current(context.userId(), context.imagePath());
    }

    public void record(Object result) {
        Context context = holder.get();
        if (context != null && result != null) {
            context.toolResults().add(result);
        }
    }

    private record Context(Long userId, String imagePath, List<Object> toolResults) {
        private Context(Long userId, String imagePath) {
            this(userId, imagePath, new ArrayList<>());
        }
    }

    public record Current(Long userId, String imagePath) {
    }

    public record Outcome<T>(T value, List<Object> toolResults) {
    }
}
