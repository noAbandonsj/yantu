package com.yantu.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MybatisPlusConfigTest {
    @Test
    void registersPaginationInterceptor() throws Exception {
        Class<?> configClass = Class.forName("com.yantu.config.MybatisPlusConfig");

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(configClass)) {
            MybatisPlusInterceptor interceptor = context.getBean(MybatisPlusInterceptor.class);
            Field interceptorsField = MybatisPlusInterceptor.class.getDeclaredField("interceptors");
            interceptorsField.setAccessible(true);
            List<?> interceptors = (List<?>) interceptorsField.get(interceptor);

            assertThat(interceptors).anyMatch(PaginationInnerInterceptor.class::isInstance);
        }
    }
}
